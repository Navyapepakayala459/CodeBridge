package com.codebridge.agent;

import com.codebridge.common.ApiException;
import com.codebridge.common.Texts;
import com.codebridge.evaluation.*;
import com.codebridge.execution.CodeSubmission;
import com.codebridge.execution.CodeSubmissionRepository;
import com.codebridge.execution.ExecutionService;
import com.codebridge.execution.Language;
import com.codebridge.execution.Verdict;
import com.codebridge.learning.*;
import com.codebridge.llm.LlmException;
import com.codebridge.problems.Problem;
import com.codebridge.problems.ProblemRepository;
import com.codebridge.problems.TestKind;
import com.codebridge.users.UserService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The central agent. It moves a session through the learning states, calls the components and decides what comes next.
 * Slow calls to the AI and to Judge0 always happen between transactions, never inside one.
 */
@Service
@RequiredArgsConstructor
public class AgentController {
    /** After this many failed attempts the student may leave the reasoning stage or see the reference solution. */
    public static final int ATTEMPTS_BEFORE_RELEASE = 3;

    private final SessionStore store;
    private final LearningSessionRepository sessions;
    private final PseudocodeSubmissionRepository submissions;
    private final ReasoningEvaluationRepository evaluations;
    private final LogicalErrorRepository errors;
    private final CounterexampleRepository counterexamples;
    private final HintRepository hints;
    private final CodeSubmissionRepository codeSubmissions;
    private final CodeDraftRepository codeDrafts;
    private final FinalEvaluationRepository finalEvaluations;
    private final ProblemRepository problems;
    private final UserService users;
    private final ExecutionService execution;
    private final TransactionTemplate transaction;

    private final ProblemAnalyzer analyzer;
    private final PseudocodeEvaluator evaluator;
    private final LogicalErrorDetector detector;
    private final CounterexampleGenerator generator;
    private final CounterexampleValidator validator;
    private final HintGenerator hintGenerator;
    private final CodeConsistencyEvaluator consistency;
    private final ComplexityAnalyzer complexity;
    private final LearningProgressAnalyzer learningProgress;

    // ---------------------------------------------------------------- 1. problem analysis

    public Long start(Long userId, Problem problem) {
        Long id = transaction.execute(t -> sessions.findByUserIdAndProblemId(userId, problem.getId()).orElseGet(() -> {
            var s = new LearningSession();
            s.setUserId(userId);
            s.setProblemId(problem.getId());
            s.setLanguage(users.profile(userId).getPreferredLanguage());
            sessions.save(s);
            store.note(s, SessionEvent.Type.STARTED, problem.getTitle());
            learningProgress.refresh(userId, problem);
            return s;
        }).getId());
        if (problem.isLibrary()) {
            analyze(userId, id, "");
        }
        return id;
    }

    public void analyze(Long userId, Long sessionId, String clarification) {
        var problem = transaction.execute(t -> {
            var s = store.owned(userId, sessionId);
            if (s.getState() != SessionState.PROBLEM_ANALYSIS) {
                return null; // already done
            }
            var p = problemOf(s);
            if (!clarification.isBlank() && !p.isLibrary()) {
                String text = (p.getClarifications() + "\n" + Texts.clean(clarification).strip()).strip();
                if (text.length() > 6000) {
                    throw ApiException.badRequest("TOO_LONG", "The clarifications are too long. Please add a new problem with a complete statement.");
                }
                p.setClarifications(text);
            }
            return p;
        });
        if (problem == null) {
            return;
        }
        try {
            var analysis = analyzer.analyze(userId, problem);
            transaction.executeWithoutResult(t -> {
                var s = store.owned(userId, sessionId);
                s.setAiUnavailable(false);
                if (analysis.isNeedsClarification()) {
                    store.note(s, SessionEvent.Type.CLARIFICATION_NEEDED, analysis.getClarifyingQuestions().size() + " open questions");
                } else {
                    store.move(s, SessionState.REASONING_REQUIRED, SessionEvent.Type.ANALYZED, analysis.getObjective());
                }
            });
        } catch (LlmException e) {
            transaction.executeWithoutResult(t -> store.owned(userId, sessionId).setAiUnavailable(true));
            throw e;
        }
    }

    // ---------------------------------------------------------------- 2. reasoning

    private record Attempt(Problem problem, PseudocodeSubmission submission, String previousText, List<LogicalError> previousErrors) {}

    public void submitPseudocode(Long userId, Long sessionId, String text) {
        String content = Texts.clean(text).strip();
        Attempt attempt = transaction.execute(t -> openAttempt(userId, sessionId, content));
        try {
            var raw = evaluator.evaluate(userId, attempt.problem(), users.profile(userId).getSkillLevel(), content,
                    attempt.previousText(), attempt.previousErrors());
            var found = detector.detect(raw, content);
            var checked = found.isEmpty() ? List.<CounterexampleValidator.Checked>of()
                    : findCounterexamples(userId, attempt.problem(), content, found, raw.counterexamples());
            transaction.executeWithoutResult(t -> closeAttempt(userId, sessionId, attempt, raw, found, checked));
        } catch (RuntimeException e) {
            transaction.executeWithoutResult(t -> {
                var s = store.owned(userId, sessionId);
                s.setAiUnavailable(e instanceof LlmException);
                store.move(s, SessionState.REASONING_REQUIRED, SessionEvent.Type.EVALUATION_FAILED, "The attempt was saved but not checked");
            });
            throw e;
        }
    }

    private Attempt openAttempt(Long userId, Long sessionId, String content) {
        var s = store.owned(userId, sessionId);
        s.setPseudocodeDraft(content);
        store.move(s, SessionState.REASONING_EVALUATION, SessionEvent.Type.PSEUDOCODE_SUBMITTED, "");
        var earlier = submissions.findBySessionIdOrderByAttemptNo(sessionId);
        var last = evaluations.latest(sessionId);
        String previousText = last.map(e -> submissions.findById(e.getSubmissionId()).orElseThrow().getContent()).orElse(null);
        var previousErrors = last.map(e -> errors.findByEvaluationIdOrderById(e.getId())).orElse(List.of());
        PseudocodeSubmission submission;
        if (!earlier.isEmpty() && earlier.getLast().getContent().equals(content)
                && last.filter(e -> e.getSubmissionId().equals(earlier.getLast().getId())).isEmpty()) {
            submission = earlier.getLast(); // same text again after a failed check
        } else {
            submission = new PseudocodeSubmission();
            submission.setSessionId(sessionId);
            submission.setAttemptNo(earlier.size() + 1);
            submission.setContent(content);
            submissions.save(submission);
        }
        return new Attempt(problemOf(s), submission, previousText, previousErrors);
    }

    /** Validates the proposed counterexamples. When none could be verified it asks for better ones, once. */
    private List<CounterexampleValidator.Checked> findCounterexamples(Long userId, Problem problem, String pseudocode,
                                                                      List<LogicalError> found, List<AiAnswers.Example> proposed) {
        var checked = new ArrayList<>(validator.check(problem, proposed));
        boolean verified = checked.stream().anyMatch(c -> c.result() == CounterexampleValidator.Result.VERIFIED);
        boolean unverifiable = checked.stream().anyMatch(c -> c.result() == CounterexampleValidator.Result.UNVERIFIED);
        if (!verified && !unverifiable && problem.hasReference() && LogicalErrorDetector.hasHigh(found)) {
            try {
                checked.addAll(validator.check(problem, generator.generate(userId, problem, pseudocode, found, checked)));
            } catch (LlmException e) {
                // The evaluation itself is still useful without a counterexample.
            }
        }
        return checked;
    }

    private void closeAttempt(Long userId, Long sessionId, Attempt attempt, AiAnswers.Evaluation raw, List<LogicalError> found,
                              List<CounterexampleValidator.Checked> checked) {
        var usable = checked.stream().filter(CounterexampleValidator.Checked::isUsable).toList();
        boolean refuted = usable.isEmpty() && checked.stream().anyMatch(c -> c.result() == CounterexampleValidator.Result.REFUTED);
        int score = ScoringRubric.reasoning(raw.logicScore(), raw.completenessScore(), raw.edgeCaseScore(),
                raw.dataStructureScore(), raw.terminationScore());
        var status = ScoringRubric.decide(score, raw.confidence(), LogicalErrorDetector.hasHigh(found), refuted);

        var e = new ReasoningEvaluation();
        e.setSubmissionId(attempt.submission().getId());
        e.setStatus(status);
        e.setScore(score);
        e.setLogicScore(raw.logicScore());
        e.setCompletenessScore(raw.completenessScore());
        e.setEdgeCaseScore(raw.edgeCaseScore());
        e.setDataStructureScore(raw.dataStructureScore());
        e.setTerminationScore(raw.terminationScore());
        e.setConfidence(raw.confidence());
        e.setStrengths(raw.strengths());
        e.setMissingRequirements(raw.missingRequirements());
        e.setImprovements(attempt.previousText() == null ? List.of() : raw.improvements());
        e.setNextAction(raw.nextAction());
        e.setLimitations((refuted ? "The reference solution did not confirm the reported error, so treat it with care. " : "") + raw.limitations());
        evaluations.save(e);
        found.forEach(x -> x.setEvaluationId(e.getId()));
        errors.saveAll(found);
        for (var c : usable) {
            counterexamples.save(toEntity(e.getId(), c, attempt.submission().getContent()));
        }
        learningProgress.recordMistakes(userId, attempt.problem().getId(), attempt.previousErrors(), found);

        var s = store.owned(userId, sessionId);
        s.setAiUnavailable(false);
        boolean verified = usable.stream().anyMatch(c -> c.result() == CounterexampleValidator.Result.VERIFIED);
        SessionState next;
        if (status == ReasoningStatus.READY) {
            s.setExploratory(false);
            next = SessionState.IMPLEMENTATION_READY;
        } else {
            s.setFailedReasoning(s.getFailedReasoning() + 1);
            // A first failure with a proven counterexample is a chance to find the mistake alone. Otherwise offer a hint.
            next = verified && s.getFailedReasoning() == 1 ? SessionState.REVISION_REQUIRED : SessionState.HINT_AVAILABLE;
        }
        store.move(s, next, SessionEvent.Type.REASONING_EVALUATED, "Reasoning score " + score);
        learningProgress.refresh(userId, attempt.problem());
    }

    private static Counterexample toEntity(Long evaluationId, CounterexampleValidator.Checked c, String pseudocode) {
        var x = new Counterexample();
        x.setEvaluationId(evaluationId);
        x.setCategory(c.example().category());
        x.setInput(c.example().input());
        x.setExpectedOutput(c.expected());
        x.setPredictedOutput(c.example().predictedOutput());
        x.setPseudocodeStep(LogicalErrorDetector.quoteOrEmpty(c.example().pseudocodeStep(), pseudocode));
        x.setExplanation(c.example().explanation());
        x.setGuidance(c.example().guidance());
        x.setVerification(c.result() == CounterexampleValidator.Result.VERIFIED ? Verification.VERIFIED : Verification.UNVERIFIED);
        x.setVerificationNote(c.note());
        return x;
    }

    /** Returns why the student may start coding without a confirmed approach, or null when it is not allowed yet. */
    public String exploratoryReason(LearningSession s, ReasoningEvaluation latest) {
        if (s.getState() == SessionState.IMPLEMENTATION_READY || s.getState() == SessionState.COMPLETED || s.getState().isBusy()) {
            return null;
        }
        if (s.isAiUnavailable()) {
            return "The AI could not check your reasoning.";
        }
        if (latest != null && latest.getStatus() == ReasoningStatus.UNCERTAIN) {
            return "The reasoning check was not certain about your approach.";
        }
        return s.getFailedReasoning() >= ATTEMPTS_BEFORE_RELEASE ? "You have worked on your reasoning several times." : null;
    }

    public void startExploratory(Long userId, Long sessionId) {
        transaction.executeWithoutResult(t -> {
            var s = store.owned(userId, sessionId);
            String reason = exploratoryReason(s, evaluations.latest(sessionId).orElse(null));
            if (reason == null) {
                throw ApiException.conflict("NOT_ALLOWED_YET", "Write down your approach first. Exploratory mode opens when the check is uncertain, is not available, or after "
                        + ATTEMPTS_BEFORE_RELEASE + " attempts.");
            }
            s.setExploratory(true);
            store.move(s, SessionState.IMPLEMENTATION_READY, SessionEvent.Type.EXPLORATORY_STARTED, reason);
        });
    }

    // ---------------------------------------------------------------- 3. hints

    public void giveHint(Long userId, Long sessionId) {
        var session = store.owned(userId, sessionId);
        if (session.getState() == SessionState.PROBLEM_ANALYSIS || session.getState().isBusy()) {
            throw ApiException.conflict("WRONG_STAGE", "Hints are available once the problem has been analysed.");
        }
        var problem = problemOf(session);
        var attempts = submissions.findBySessionIdOrderByAttemptNo(sessionId);
        Long submissionId = attempts.isEmpty() ? null : attempts.getLast().getId();
        var latestErrors = evaluations.latest(sessionId).map(e -> errors.findByEvaluationIdOrderById(e.getId())).orElse(List.of());
        var previous = hints.findBySessionIdOrderById(sessionId);
        int highest = previous.stream().filter(h -> java.util.Objects.equals(h.getSubmissionId(), submissionId))
                .mapToInt(Hint::getLevel).max().orElse(0);
        var category = latestErrors.isEmpty() ? null : latestErrors.getFirst().getCategory();
        var skill = users.profile(userId).getSkillLevel();
        var decision = HintLevelPolicy.decide(new HintLevelPolicy.Situation(skill, problem.getDifficulty(),
                session.getFailedReasoning() + session.getFailedSubmissions(), category, highest,
                category != null && learningProgress.isRepeated(userId, category)));

        var lastCode = session.getState() == SessionState.IMPLEMENTATION_READY || session.getState() == SessionState.COMPLETED
                ? codeSubmissions.findFirstBySessionIdOrderByIdDesc(sessionId).orElse(null) : null;
        var written = hintGenerator.write(userId, new HintGenerator.Request(problem, skill, session.getPseudocodeDraft(),
                lastCode == null ? null : lastCode.getSource(), lastCode == null ? null : describe(lastCode),
                latestErrors, previous, decision.level()));
        transaction.executeWithoutResult(t -> {
            var hint = new Hint();
            hint.setSessionId(sessionId);
            hint.setSubmissionId(submissionId);
            hint.setLevel(written.level());
            hint.setCategory(category);
            hint.setContent(written.content());
            hint.setSource(written.source());
            hint.setLevelReason(written.level() == decision.level() ? decision.reason()
                    : "The next written hint for this problem, because the AI is not available.");
            hints.save(hint);
            store.note(store.owned(userId, sessionId), SessionEvent.Type.HINT_GIVEN, "Level " + written.level());
            learningProgress.refresh(userId, problem);
        });
    }

    /** Facts about the last run for the hint prompt. Hidden test data is left out. */
    private String describe(CodeSubmission code) {
        var text = new StringBuilder(code.getVerdict() + ", passed " + code.getPassed() + " of " + code.getTotal());
        if (code.getVerdict() == Verdict.COMPILATION_ERROR) {
            text.append("\nCompiler message: ").append(Texts.limit(code.getCompileOutput(), 1500));
        }
        execution.resultsOf(code.getId()).stream()
                .filter(r -> r.getKind() != TestKind.HIDDEN && r.getVerdict() != Verdict.ACCEPTED).findFirst()
                .ifPresent(r -> text.append("\nInput: ").append(Texts.limit(r.getInput(), 500))
                        .append("\nExpected: ").append(Texts.limit(r.getExpectedOutput(), 500))
                        .append("\nActual: ").append(Texts.limit(r.getActualOutput(), 500))
                        .append("\nError: ").append(Texts.limit(r.getErrorOutput(), 800)));
        return text.toString();
    }

    // ---------------------------------------------------------------- 4. code

    /** Runs the samples or a custom input. This is practice, so it does not change the learning state. */
    public CodeSubmission runCode(Long userId, Long sessionId, Language language, String source, String customInput) {
        var session = transaction.execute(t -> {
            var s = store.owned(userId, sessionId);
            LearningStateMachine.check(s.getState(), SessionState.CODE_EXECUTION);
            rememberCode(s, language, source);
            return s;
        });
        return customInput == null ? execution.runSamples(sessionId, session.getProblemId(), language, source)
                : execution.runCustom(sessionId, language, source, customInput);
    }

    public CodeSubmission submitCode(Long userId, Long sessionId, Language language, String source) {
        var problem = transaction.execute(t -> {
            var s = store.owned(userId, sessionId);
            store.move(s, SessionState.CODE_EXECUTION, SessionEvent.Type.CODE_SUBMITTED, language.name());
            rememberCode(s, language, source);
            return problemOf(s);
        });
        CodeSubmission result;
        try {
            result = execution.submit(sessionId, problem.getId(), language, source);
        } catch (RuntimeException e) {
            transaction.executeWithoutResult(t -> {
                var s = store.owned(userId, sessionId);
                store.move(s, SessionStore.codingState(s), SessionEvent.Type.EXECUTION_FAILED, "The code was saved but not judged");
            });
            throw e;
        }
        if (result.getPassed() < result.getTotal()) {
            transaction.executeWithoutResult(t -> {
                var s = store.owned(userId, sessionId);
                s.setFailedSubmissions(s.getFailedSubmissions() + 1);
                store.move(s, SessionStore.codingState(s), SessionEvent.Type.TESTS_FAILED, "Passed " + result.getPassed() + " of " + result.getTotal() + " tests");
            });
            return result;
        }
        transaction.executeWithoutResult(t -> {
            var s = store.owned(userId, sessionId);
            if (s.getSolvedAt() == null) {
                s.setSolvedAt(Instant.now());
            }
            store.move(s, SessionState.FINAL_EVALUATION, SessionEvent.Type.SOLVED, "Passed all " + result.getTotal() + " tests");
            var f = new FinalEvaluation();
            f.setSessionId(sessionId);
            f.setSubmissionId(result.getId());
            f.setPassPercentage(100);
            f.setReasoningScore(evaluations.latest(sessionId).map(ReasoningEvaluation::getScore).orElse(null));
            finalEvaluations.save(f);
        });
        try {
            review(userId, sessionId);
        } catch (LlmException e) {
            // The solution counts as solved. The student can ask for the review again later.
        } finally {
            transaction.executeWithoutResult(t -> {
                store.move(store.owned(userId, sessionId), SessionState.COMPLETED, SessionEvent.Type.FINAL_REVIEWED, "");
                learningProgress.refresh(userId, problem);
            });
        }
        return result;
    }

    private void rememberCode(LearningSession s, Language language, String source) {
        s.setLanguage(language);
        var draft = codeDrafts.findBySessionIdAndLanguage(s.getId(), language).orElseGet(CodeDraft::new);
        draft.setSessionId(s.getId());
        draft.setLanguage(language);
        draft.setSource(Texts.clean(source));
        codeDrafts.save(draft);
    }

    // ---------------------------------------------------------------- 5. final evaluation

    /** Adds the AI review to the latest final evaluation, unless it already has one. */
    public void review(Long userId, Long sessionId) {
        var session = store.owned(userId, sessionId);
        var problem = problemOf(session);
        var open = finalEvaluations.findFirstBySessionIdOrderByIdDesc(sessionId)
                .orElseThrow(() -> ApiException.conflict("NOT_SOLVED", "Submit a solution that passes all tests first."));
        if (open.isAiReviewed()) {
            return;
        }
        var code = codeSubmissions.findById(open.getSubmissionId()).orElseThrow();
        var attempts = submissions.findBySessionIdOrderByAttemptNo(sessionId);
        String pseudocode = attempts.isEmpty() ? "" : attempts.getLast().getContent();
        var r = consistency.review(userId, problem, users.profile(userId).getSkillLevel(), pseudocode, code);
        transaction.executeWithoutResult(t -> {
            var f = finalEvaluations.findById(open.getId()).orElseThrow();
            f.setAiReviewed(true);
            f.setReadabilityScore(r.readabilityScore());
            f.setQualityScore(r.qualityScore());
            f.setImplementationScore(ScoringRubric.implementation(f.getPassPercentage(), r.readabilityScore(), r.qualityScore()));
            f.setConsistencyScore(pseudocode.isEmpty() ? null : r.consistencyScore());
            f.setConsistencyNote(r.consistencyNote());
            f.setApproachDiffers(!pseudocode.isEmpty() && r.approachDiffers());
            f.setEstimatedTime(shorten(r.estimatedTime()));
            f.setEstimatedSpace(shorten(r.estimatedSpace()));
            f.setComplexityNote(complexity.compare(r.complexityNote(), r.estimatedTime(), problem.getExpectedTime()));
            f.setPotentialIssues(r.potentialIssues());
            f.setSuggestions(r.suggestions());
            f.setSummary(r.summary());
        });
    }

    private static String shorten(String text) {
        return text.length() <= 120 ? text : text.substring(0, 120);
    }

    public void acknowledgeApproach(Long userId, Long sessionId) {
        transaction.executeWithoutResult(t -> {
            var s = store.owned(userId, sessionId);
            var f = finalEvaluations.findFirstBySessionIdOrderByIdDesc(sessionId).filter(FinalEvaluation::isApproachDiffers)
                    .orElseThrow(() -> ApiException.conflict("NOTHING_TO_CONFIRM", "There is no changed approach to confirm."));
            if (!f.isApproachAcknowledged()) {
                f.setApproachAcknowledged(true);
                store.note(s, SessionEvent.Type.APPROACH_ACKNOWLEDGED, "");
            }
        });
    }

    // ---------------------------------------------------------------- 6. other steps

    public boolean canReveal(LearningSession s, Problem problem) {
        return problem.hasReference() && !s.getState().isBusy()
                && (s.getSolvedAt() != null || s.getFailedReasoning() + s.getFailedSubmissions() >= ATTEMPTS_BEFORE_RELEASE);
    }

    public String reveal(Long userId, Long sessionId) {
        return transaction.execute(t -> {
            var s = store.owned(userId, sessionId);
            var problem = problemOf(s);
            if (!canReveal(s, problem)) {
                throw ApiException.conflict("NOT_ALLOWED_YET", problem.hasReference()
                        ? "The reference solution opens after you solve the problem or after " + ATTEMPTS_BEFORE_RELEASE + " failed attempts."
                        : "Your own problems have no reference solution.");
            }
            if (s.getSolutionRevealedAt() == null) {
                s.setSolutionRevealedAt(Instant.now());
                store.note(s, SessionEvent.Type.SOLUTION_REVEALED, s.getSolvedAt() == null ? "Before solving" : "After solving");
            }
            return problem.getReferenceSolution();
        });
    }

    /** Lets the student practise the reasoning again. History and the solved mark stay. */
    public void restart(Long userId, Long sessionId) {
        transaction.executeWithoutResult(t -> {
            var s = store.owned(userId, sessionId);
            s.setFailedReasoning(0);
            s.setFailedSubmissions(0);
            s.setExploratory(false);
            store.move(s, SessionState.REASONING_REQUIRED, SessionEvent.Type.RESTARTED, "");
        });
    }

    private Problem problemOf(LearningSession s) {
        return problems.findById(s.getProblemId()).orElseThrow(() -> ApiException.notFound("The problem"));
    }
}
