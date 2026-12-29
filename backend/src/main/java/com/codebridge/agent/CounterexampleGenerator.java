package com.codebridge.agent;

import com.codebridge.evaluation.LogicalError;
import com.codebridge.llm.LlmGateway;
import com.codebridge.problems.Problem;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Agent component 4. Asks for better counterexamples when the first ones did not survive validation. */
@Component
@RequiredArgsConstructor
public class CounterexampleGenerator {
    private static final String TASK = """
            The student's pseudocode has the listed errors, but the earlier counterexamples were rejected for the listed reasons.
            Give at most 2 new counterexamples. Each input must be small, follow the input format exactly and obey every \
            constraint. Trace the pseudocode as written. The predicted output must differ from the correct output. \
            If no input makes the pseudocode fail, return an empty list.
            Explanations and guidance must not state the corrected step.
            """;

    private final LlmGateway llm;
    private final Prompts prompts;

    public List<AiAnswers.Example> generate(Long userId, Problem problem, String pseudocode, List<LogicalError> errors,
                                            List<CounterexampleValidator.Checked> rejected) {
        var data = prompts.problem(problem, true);
        data.put("pseudocodeLines", Prompts.numbered(pseudocode));
        data.put("errors", errors.stream().map(e -> e.getCategory() + ": " + e.getDescription()).toList());
        data.put("rejected", rejected.stream().map(c -> List.of(c.example().input(), c.note())).toList());
        return llm.ask(userId, new LlmGateway.Task<>("Counterexample generation", "counterexamples", prompts.system(TASK),
                prompts.data(data), true, AiAnswers.Examples.class,
                a -> a.counterexamples().stream()
                        .map(x -> SolutionGuard.check(x.explanation() + "\n" + x.guidance(), problem.getReferenceSolution(), 0))
                        .flatMap(Optional::stream).findFirst())).counterexamples();
    }
}
