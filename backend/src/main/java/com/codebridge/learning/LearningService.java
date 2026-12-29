package com.codebridge.learning;

import com.codebridge.agent.AgentController;
import com.codebridge.agent.NextAction;
import com.codebridge.agent.ProblemAnalyzer;
import com.codebridge.agent.SocraticMentor;
import com.codebridge.agent.StarterCode;
import com.codebridge.agent.UnderstandingCoach;
import com.codebridge.agent.WhatIfCatalog;
import com.codebridge.common.ApiException;
import com.codebridge.common.Texts;
import com.codebridge.evaluation.*;
import com.codebridge.evaluation.EvaluationDtos.*;
import com.codebridge.execution.CodeExecutor;
import com.codebridge.execution.CodeSubmission;
import com.codebridge.execution.CodeSubmissionRepository;
import com.codebridge.execution.ExecutionResult;
import com.codebridge.execution.ExecutionService;
import com.codebridge.execution.Language;
import com.codebridge.learning.LearningDtos.*;
import com.codebridge.llm.LlmGateway;
import com.codebridge.problems.Problem;
import com.codebridge.problems.ProblemAnalysis;
import com.codebridge.problems.ProblemDtos.AnalysisResponse;
import com.codebridge.problems.ProblemService;
import com.codebridge.users.UserService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Reads sessions for the workspace, saves drafts and handles the reflection steps after solving. */
@Service
@RequiredArgsConstructor
public class LearningService {
    private final SessionStore store;
    private final LearningSessionRepository sessions;
    private final PseudocodeSubmissionRepository submissions;
    private final ReasoningEvaluationRepository evaluations;
    private final LogicalErrorRepository errors;
    private final CounterexampleRepository counterexamples;
    private final HintRepository hints;
    private final CodeDraftRepository codeDrafts;
    private final CodeSubmissionRepository codeSubmissions;
    private final FinalEvaluationRepository finalEvaluations;
    private final MentorMessageRepository messages;
    private final SolutionExplanationRepository explanations;
    private final WhatIfAnswerRepository whatIfAnswers;
    private final ProblemService problems;
    private final UserService users;
    private final ExecutionService execution;
    private final CodeExecutor executor;
    private final LlmGateway llm;
    private final AgentController agent;
    private final ProblemAnalyzer analyzer;
    private final SocraticMentor mentor;
    private final UnderstandingCoach coach;
    private final TransactionTemplate transaction;

    public SessionView view(Long userId, Long sessionId) {
        var s = store.owned(userId, sessionId);
        var problem = problems.ofSession(s.getProblemId());
        var analysis = analyzer.stored(problem.getId()).orElse(null);
        var skill = users.profile(userId).getSkillLevel();
        var scored = evaluations.ofSession(sessionId).stream().collect(Collectors.toMap(ReasoningEvaluation::getSubmissionId, this::reasoningView));
        var attempts = submissions.findBySessionIdOrderByAttemptNo(sessionId).stream()
                .map(p -> new AttemptView(p.getAttemptNo(), p.getContent(), p.getCreatedAt(), scored.get(p.getId()))).toList();
        boolean verified = !attempts.isEmpty() && attempts.getLast().evaluation() != null
                && attempts.getLast().evaluation().counterexamples().stream().anyMatch(c -> c.verification() == Verification.VERIFIED);
        var drafts = new EnumMap<Language, String>(Language.class);
        codeDrafts.findBySessionId(sessionId).forEach(d -> drafts.put(d.getLanguage(), d.getSource()));
        var starters = new EnumMap<Language, String>(Language.class);
        for (var language : Language.values()) {
            starters.put(language, StarterCode.of(problem, language, skill));
        }
        return new SessionView(s.getId(), s.getState(), NextAction.of(s, analysis, verified), problems.detail(userId, problem),
                analysis == null ? null : AnalysisResponse.of(analysis), skill, s.getLanguage(), s.getPseudocodeDraft(), drafts, starters,
                s.isExploratory(), agent.exploratoryReason(s, evaluations.latest(sessionId).orElse(null)), agent.canReveal(s, problem),
                s.getSolutionRevealedAt() != null, problem.hasReference(), s.getSolvedAt(), llm.isConfigured(), executor.isConfigured(),
                attempts, hints.findBySessionIdOrderById(sessionId).stream().map(HintView::of).toList(),
                codeSubmissions.findFirstBySessionIdOrderByIdDesc(sessionId).map(execution::view).orElse(null),
                finalEvaluations.findFirstBySessionIdOrderByIdDesc(sessionId).map(f -> finalView(f, analysis)).orElse(null));
    }

    private ReasoningView reasoningView(ReasoningEvaluation e) {
        return ReasoningView.of(e, errors.findByEvaluationIdOrderById(e.getId()), counterexamples.findByEvaluationIdOrderById(e.getId()));
    }

    private FinalView finalView(FinalEvaluation f, ProblemAnalysis analysis) {
        var results = execution.resultsOf(f.getSubmissionId());
        return new FinalView(f.getId(), f.getSubmissionId(), f.getPassPercentage(), f.getReasoningScore(), f.isAiReviewed(),
                f.getImplementationScore(), f.getReadabilityScore(), f.getQualityScore(), f.getConsistencyScore(), f.getConsistencyNote(),
                f.isApproachDiffers(), f.isApproachAcknowledged(), f.getEstimatedTime(), f.getEstimatedSpace(), f.getComplexityNote(),
                analysis == null ? "" : analysis.getExpectedComplexity(),
                results.stream().map(ExecutionResult::getTimeMs).filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null),
                results.stream().map(ExecutionResult::getMemoryKb).filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null),
                f.getPotentialIssues(), f.getSuggestions(), f.getSummary(), ScoringRubric.IMPLEMENTATION, f.getCreatedAt());
    }

    public List<CounterexampleView> counterexamples(Long userId, Long sessionId) {
        store.owned(userId, sessionId);
        return evaluations.ofSession(sessionId).stream()
                .flatMap(e -> counterexamples.findByEvaluationIdOrderById(e.getId()).stream()).map(CounterexampleView::of).toList();
    }

    public void saveDraft(Long userId, Long sessionId, DraftRequest draft) {
        transaction.executeWithoutResult(t -> {
            store.owned(userId, sessionId);
            if (draft.language() != null && draft.source() != null) {
                var d = codeDrafts.findBySessionIdAndLanguage(sessionId, draft.language()).orElseGet(CodeDraft::new);
                d.setSessionId(sessionId);
                d.setLanguage(draft.language());
                d.setSource(Texts.clean(draft.source()));
                codeDrafts.save(d);
            }
            if (draft.pseudocode() != null) {
                sessions.saveDraft(sessionId, Texts.clean(draft.pseudocode()));
            }
        });
    }

    // ---------------------------------------------------------------- mentor

    public List<MentorMessageView> conversation(Long userId, Long sessionId) {
        store.owned(userId, sessionId);
        return messages.findBySessionIdOrderById(sessionId).stream().map(MentorMessageView::of).toList();
    }

    public List<MentorMessageView> askMentor(Long userId, Long sessionId, String text) {
        var s = store.owned(userId, sessionId);
        var question = message(sessionId, MentorMessage.Author.STUDENT, Texts.clean(text).strip());
        var conversation = new ArrayList<>(messages.findBySessionIdOrderById(sessionId));
        conversation.add(question);
        String code = codeDrafts.findBySessionIdAndLanguage(sessionId, s.getLanguage()).map(CodeDraft::getSource).orElse("");
        String reply = mentor.answer(userId, problems.ofSession(s.getProblemId()), users.profile(userId).getSkillLevel(),
                s.getState().name(), s.getPseudocodeDraft(), code, conversation);
        // Both are saved together, so a failed answer leaves no question without a reply.
        messages.saveAll(List.of(question, message(sessionId, MentorMessage.Author.MENTOR, reply)));
        return conversation(userId, sessionId);
    }

    private static MentorMessage message(Long sessionId, MentorMessage.Author author, String content) {
        var m = new MentorMessage();
        m.setSessionId(sessionId);
        m.setAuthor(author);
        m.setContent(content);
        return m;
    }

    // ---------------------------------------------------------------- reflection after solving

    public ExplanationView explanation(Long userId, Long sessionId) {
        store.owned(userId, sessionId);
        return explanations.findFirstBySessionIdOrderByIdDesc(sessionId).map(ExplanationView::of).orElse(null);
    }

    public ExplanationView explain(Long userId, Long sessionId, ExplanationRequest answer) {
        var s = solved(userId, sessionId);
        var check = coach.explanation(userId, problems.ofSession(s.getProblemId()), solutionCode(sessionId), answer);
        return transaction.execute(t -> {
            var e = new SolutionExplanation();
            e.setSessionId(sessionId);
            e.setWhyItWorks(Texts.clean(answer.whyItWorks()));
            e.setDataStructure(Texts.clean(answer.dataStructure()));
            e.setEdgeCases(Texts.clean(answer.edgeCases()));
            e.setComplexity(Texts.clean(answer.complexity()));
            e.setUnderstanding(check.understanding());
            e.setFeedback(check.feedback());
            e.setGaps(check.gaps());
            explanations.save(e);
            store.note(store.owned(userId, sessionId), SessionEvent.Type.SOLUTION_EXPLAINED, check.understanding().name());
            return ExplanationView.of(e);
        });
    }

    public WhatIfResponse whatIf(Long userId, Long sessionId) {
        var s = solved(userId, sessionId);
        return new WhatIfResponse(questions(s), whatIfAnswers.findBySessionIdOrderById(sessionId).stream().map(WhatIfView::of).toList());
    }

    public WhatIfResponse answerWhatIf(Long userId, Long sessionId, WhatIfRequest request) {
        var s = solved(userId, sessionId);
        if (!questions(s).contains(request.question())) {
            throw ApiException.badRequest("UNKNOWN_QUESTION", "Please choose one of the listed questions.");
        }
        var check = coach.whatIf(userId, problems.ofSession(s.getProblemId()), solutionCode(sessionId), request.question(), request.answer());
        transaction.executeWithoutResult(t -> {
            var a = new WhatIfAnswer();
            a.setSessionId(sessionId);
            a.setQuestion(request.question());
            a.setAnswer(Texts.clean(request.answer()));
            a.setUnderstanding(check.understanding());
            a.setFeedback(check.feedback());
            whatIfAnswers.save(a);
            store.note(store.owned(userId, sessionId), SessionEvent.Type.WHAT_IF_ANSWERED, check.understanding().name());
        });
        return whatIf(userId, sessionId);
    }

    private List<String> questions(LearningSession s) {
        return WhatIfCatalog.questions(problems.ofSession(s.getProblemId()), analyzer.stored(s.getProblemId()).orElse(null));
    }

    private LearningSession solved(Long userId, Long sessionId) {
        var s = store.owned(userId, sessionId);
        if (s.getSolvedAt() == null) {
            throw ApiException.conflict("NOT_SOLVED", "This opens after you solve the problem.");
        }
        return s;
    }

    private String solutionCode(Long sessionId) {
        return finalEvaluations.findFirstBySessionIdOrderByIdDesc(sessionId)
                .flatMap(f -> codeSubmissions.findById(f.getSubmissionId())).map(CodeSubmission::getSource).orElse("");
    }

    // ---------------------------------------------------------------- timeline

    /** Shows how the reasoning developed: attempts, issues, fixes, hints and code submissions in order. */
    public List<TimelineItem> timeline(Long userId, Long sessionId) {
        var view = view(userId, sessionId);
        var items = new ArrayList<TimelineItem>();
        ReasoningView before = null;
        for (var a : view.attempts()) {
            var now = a.evaluation();
            var issues = now == null ? List.<String>of() : now.errors().stream().map(ErrorView::categoryLabel).toList();
            var fixed = before == null || now == null ? List.<String>of()
                    : before.errors().stream().map(ErrorView::categoryLabel).filter(l -> !issues.contains(l)).toList();
            items.add(new TimelineItem("REASONING", a.createdAt(), a.attemptNo() == 1 ? "Initial approach" : "Revision " + (a.attemptNo() - 1),
                    a.content(), now == null ? null : now.score(), before == null || now == null ? null : now.score() - before.score(),
                    issues, fixed, now == null ? List.of() : now.improvements()));
            before = now == null ? before : now;
        }
        view.hints().forEach(h -> items.add(new TimelineItem("HINT", h.createdAt(), "Hint, level " + h.level(), h.content(),
                null, null, List.of(), List.of(), List.of())));
        for (var c : codeSubmissions.findBySessionIdAndKindOrderByIdAsc(sessionId, CodeSubmission.Kind.SUBMIT)) {
            boolean passed = c.getPassed() == c.getTotal();
            items.add(new TimelineItem(passed ? "SOLVED" : "CODE", c.getCreatedAt(),
                    (passed ? "Working solution" : "Code submission") + ", " + c.getPassed() + " of " + c.getTotal() + " tests passed",
                    c.getSource(), null, null, List.of(), List.of(), List.of()));
        }
        items.sort(Comparator.comparing(TimelineItem::at));
        return items;
    }
}
