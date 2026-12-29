package com.codebridge.agent;

import com.codebridge.common.ApiException;
import com.codebridge.common.Texts;
import com.codebridge.execution.CodeExecutor;
import com.codebridge.execution.ExecutionOutcome;
import com.codebridge.execution.Language;
import com.codebridge.execution.Verdict;
import com.codebridge.problems.Problem;
import com.codebridge.problems.ProblemTestCase;
import com.codebridge.problems.ProblemTestCaseRepository;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Agent component 5. Checks AI counterexamples against facts: stored tests, or the trusted reference solution
 * running in Judge0. Without such a source the counterexample stays UNVERIFIED.
 */
@Component
@RequiredArgsConstructor
public class CounterexampleValidator {
    private static final String BAD_INPUT = "__CODEBRIDGE_INVALID_INPUT__";

    private final ProblemTestCaseRepository tests;
    private final CodeExecutor executor;

    public enum Result { VERIFIED, UNVERIFIED, REFUTED, INVALID_INPUT }

    /** expected is the trusted output when verified, otherwise the AI's own claim. */
    public record Checked(AiAnswers.Example example, Result result, String expected, String note) {
        public boolean isUsable() {
            return result == Result.VERIFIED || result == Result.UNVERIFIED;
        }
    }

    public List<Checked> check(Problem problem, List<AiAnswers.Example> examples) {
        var known = tests.findByProblemIdOrderByPosition(problem.getId()).stream().collect(Collectors.toMap(
                t -> Texts.normalizeOutput(t.getInput()), Function.identity(), (a, b) -> a));
        var toRun = examples.stream().filter(e -> !known.containsKey(Texts.normalizeOutput(e.input()))).toList();
        List<ExecutionOutcome> outcomes = null;
        String reason = "This problem has no reference solution, so the expected output could not be checked.";
        if (!toRun.isEmpty() && problem.hasReference()) {
            try {
                outcomes = executor.run(Language.PYTHON, program(problem), toRun.stream().map(e -> withNewline(e.input())).toList());
            } catch (ApiException e) {
                reason = "The code runner was not available, so the expected output could not be checked.";
            }
        }
        var result = new ArrayList<Checked>();
        for (var example : examples) {
            ProblemTestCase test = known.get(Texts.normalizeOutput(example.input()));
            if (test != null) {
                result.add(compare(example, test.getExpectedOutput(), "The expected output comes from a checked test case."));
            } else if (outcomes == null) {
                result.add(new Checked(example, Result.UNVERIFIED, example.expectedOutput(), reason));
            } else {
                result.add(judge(example, outcomes.get(toRun.indexOf(example))));
            }
        }
        return result;
    }

    private Checked judge(AiAnswers.Example example, ExecutionOutcome outcome) {
        if (outcome.verdict() != Verdict.RAN || outcome.stdout().contains(BAD_INPUT)) {
            return new Checked(example, Result.INVALID_INPUT, "", "The input does not follow the input format or the constraints.");
        }
        return compare(example, outcome.stdout(), "The expected output was produced by running the reference solution.");
    }

    private Checked compare(AiAnswers.Example example, String truth, String note) {
        String expected = Texts.normalizeOutput(truth);
        if (expected.equals(Texts.normalizeOutput(example.predictedOutput()))) {
            return new Checked(example, Result.REFUTED, expected, "The predicted output equals the correct output, so this input shows no error.");
        }
        return new Checked(example, Result.VERIFIED, expected, note);
    }

    /** Checks the input first and then runs the reference solution, in one Judge0 run. */
    static String program(Problem problem) {
        String validator = problem.getInputValidator() == null ? "" : problem.getInputValidator();
        return """
                import base64, io, sys
                data = sys.stdin.read()
                def run(code):
                    sys.stdin = io.StringIO(data)
                    exec(compile(base64.b64decode(code).decode(), 'program', 'exec'), {'__name__': '__main__'})
                try:
                    run('%s')
                except BaseException:
                    print('%s')
                    sys.exit(0)
                run('%s')
                """.formatted(encode(validator), BAD_INPUT, encode(problem.getReferenceSolution()));
    }

    private static String encode(String code) {
        return Base64.getEncoder().encodeToString(code.getBytes(StandardCharsets.UTF_8));
    }

    private static String withNewline(String input) {
        return input.endsWith("\n") ? input : input + "\n";
    }
}
