package com.codebridge.execution;

import com.codebridge.common.Texts;
import com.codebridge.problems.ProblemTestCase;
import com.codebridge.problems.ProblemTestCaseRepository;
import com.codebridge.problems.TestKind;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Runs student code through the sandbox, compares outputs and stores what was measured. */
@Service
@RequiredArgsConstructor
public class ExecutionService {
    private final CodeExecutor executor;
    private final ProblemTestCaseRepository tests;
    private final CodeSubmissionRepository submissions;
    private final ExecutionResultRepository results;
    private final TransactionTemplate transaction;

    /** One planned run. expected is null when the student typed a custom input. */
    private record Plan(TestKind kind, String input, String expected) {}

    public CodeSubmission runSamples(Long sessionId, Long problemId, Language language, String source) {
        return execute(sessionId, CodeSubmission.Kind.RUN, language, source,
                plans(tests.findByProblemIdAndKindOrderByPosition(problemId, TestKind.SAMPLE)));
    }

    public CodeSubmission runCustom(Long sessionId, Language language, String source, String input) {
        return execute(sessionId, CodeSubmission.Kind.RUN, language, source,
                List.of(new Plan(TestKind.CUSTOM, Texts.clean(input), null)));
    }

    public CodeSubmission submit(Long sessionId, Long problemId, Language language, String source) {
        return execute(sessionId, CodeSubmission.Kind.SUBMIT, language, source,
                plans(tests.findByProblemIdOrderByPosition(problemId)));
    }

    private List<Plan> plans(List<ProblemTestCase> cases) {
        return cases.stream().map(t -> new Plan(t.getKind(), t.getInput(), t.getExpectedOutput())).toList();
    }

    private CodeSubmission execute(Long sessionId, CodeSubmission.Kind kind, Language language, String source, List<Plan> plans) {
        String cleanSource = Texts.clean(source);
        // The sandbox call happens outside a transaction because it can take many seconds.
        var outcomes = executor.run(language, cleanSource, plans.stream().map(Plan::input).toList());

        var rows = new ArrayList<ExecutionResult>();
        for (int i = 0; i < plans.size(); i++) {
            rows.add(toRow(i + 1, plans.get(i), outcomes.get(i)));
        }
        var submission = new CodeSubmission();
        submission.setSessionId(sessionId);
        submission.setKind(kind);
        submission.setLanguage(language);
        submission.setSource(cleanSource);
        submission.setTotal(rows.size());
        submission.setPassed((int) rows.stream().filter(r -> passed(r.getVerdict())).count());
        submission.setVerdict(rows.stream().map(ExecutionResult::getVerdict).filter(v -> !passed(v)).findFirst()
                .orElse(rows.getFirst().getVerdict()));
        submission.setCompileOutput(outcomes.getFirst().compileOutput());
        return transaction.execute(status -> {
            submissions.save(submission);
            rows.forEach(r -> r.setSubmissionId(submission.getId()));
            results.saveAll(rows);
            return submission;
        });
    }

    private ExecutionResult toRow(int position, Plan plan, ExecutionOutcome outcome) {
        var verdict = outcome.verdict();
        if (verdict == Verdict.RAN && plan.expected() != null) {
            verdict = Texts.normalizeOutput(outcome.stdout()).equals(Texts.normalizeOutput(plan.expected()))
                    ? Verdict.ACCEPTED : Verdict.WRONG_ANSWER;
        }
        var row = new ExecutionResult();
        row.setPosition(position);
        row.setKind(plan.kind());
        row.setVerdict(verdict);
        row.setInput(plan.input());
        row.setExpectedOutput(plan.expected());
        row.setActualOutput(outcome.stdout());
        row.setErrorOutput(outcome.errorOutput());
        row.setTimeMs(outcome.timeMs());
        row.setMemoryKb(outcome.memoryKb());
        return row;
    }

    private static boolean passed(Verdict verdict) {
        return verdict == Verdict.ACCEPTED || verdict == Verdict.RAN;
    }

    public ExecutionDtos.SubmissionResponse view(CodeSubmission submission) {
        return ExecutionDtos.SubmissionResponse.of(submission, results.findBySubmissionIdOrderByPosition(submission.getId()));
    }

    public List<ExecutionResult> resultsOf(Long submissionId) {
        return results.findBySubmissionIdOrderByPosition(submissionId);
    }
}
