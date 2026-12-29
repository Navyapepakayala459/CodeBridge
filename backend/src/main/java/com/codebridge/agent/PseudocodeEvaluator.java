package com.codebridge.agent;

import com.codebridge.evaluation.LogicalError;
import com.codebridge.llm.LlmGateway;
import com.codebridge.problems.Problem;
import com.codebridge.users.SkillLevel;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Agent component 2. Rates the pseudocode and proposes errors and counterexamples in one AI call. */
@Component
@RequiredArgsConstructor
public class PseudocodeEvaluator {
    private static final String TASK = """
            Evaluate the student's pseudocode for the problem. It may be natural language, numbered steps, structured \
            pseudocode or a mix. Judge the reasoning, not the writing style or grammar.
            - Follow the pseudocode exactly as written. Do not silently repair it. Trace it on the samples and on edge cases.
            - Check logic, completeness, initialization, conditions, loops, assumptions, off-by-one errors, edge cases, \
            data structures and termination.
            - A correct approach that differs from the reference is fully correct. A slow but correct approach that fits the \
            constraints is not an error.
            - Do not demand details that any beginner would add while coding, such as reading input.
            - Report only real errors. HIGH means a wrong answer for some valid input. MEDIUM means an important step is unclear \
            or missing. LOW is a small improvement.
            - For each HIGH error give a small counterexample that obeys the input format and constraints, written exactly as the \
            program input. The predicted output is what the pseudocode as written would give, and it must differ from the \
            expected output. Leave it empty when you cannot infer it.
            - Guidance asks a question or points at the place. It never states the corrected step.
            - If the text is not an attempt at this problem, give low scores and report INCOMPLETE_LOGIC.
            - Compare with the previous attempt, when there is one, to fill improvements.
            - In limitations, say in one sentence what you could not be sure about.
            """;

    private final LlmGateway llm;
    private final Prompts prompts;

    public AiAnswers.Evaluation evaluate(Long userId, Problem problem, SkillLevel level, String pseudocode,
                                         String previousPseudocode, List<LogicalError> previousErrors) {
        var data = prompts.problem(problem, true);
        data.put("studentLevel", level);
        data.put("pseudocodeLines", Prompts.numbered(pseudocode));
        if (previousPseudocode != null) {
            data.put("previousAttemptLines", Prompts.numbered(previousPseudocode));
            data.put("previousErrors", previousErrors.stream().map(e -> e.getCategory() + ": " + e.getDescription()).toList());
        }
        return llm.ask(userId, new LlmGateway.Task<>("Pseudocode evaluation", "pseudocode-evaluation", prompts.system(TASK),
                prompts.data(data), true, AiAnswers.Evaluation.class,
                e -> SolutionGuard.check(visibleText(e), problem.getReferenceSolution(), 0)));
    }

    private static String visibleText(AiAnswers.Evaluation e) {
        return Stream.of(
                e.strengths().stream(), e.missingRequirements().stream(), Stream.of(e.nextAction()),
                e.errors().stream().flatMap(x -> Stream.of(x.description(), x.guidance())),
                e.counterexamples().stream().flatMap(x -> Stream.of(x.explanation(), x.guidance())))
                .flatMap(s -> s).reduce("", (a, b) -> a + "\n" + b);
    }
}
