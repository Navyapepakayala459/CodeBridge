package com.codebridge.agent;

import com.codebridge.execution.CodeSubmission;
import com.codebridge.llm.LlmGateway;
import com.codebridge.problems.Problem;
import com.codebridge.users.SkillLevel;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Agent component 8. Reviews working code and compares it with the final pseudocode. */
@Component
@RequiredArgsConstructor
public class CodeConsistencyEvaluator {
    private static final String TASK = """
            The code below was executed and passed every test. Review it for a student.
            - Rate readability, quality and how closely the code follows the pseudocode.
            - A correct solution that uses another approach is not a mistake. Then set approachDiffers to true and explain the \
            difference in consistencyNote in a neutral way.
            - When the pseudocode is empty, set approachDiffers to false, consistencyScore to 0 and say in consistencyNote that \
            there was no pseudocode to compare with.
            - Estimate time and extra space complexity of the code in Big-O notation and explain briefly why.
            - List only realistic potential issues and useful suggestions. Empty lists are fine.
            - Do not paste a rewritten solution. The summary says what the student practised and what to try next.
            """;

    private final LlmGateway llm;
    private final Prompts prompts;

    public AiAnswers.CodeReview review(Long userId, Problem problem, SkillLevel level, String pseudocode, CodeSubmission code) {
        var data = prompts.problem(problem, false);
        data.put("studentLevel", level);
        data.put("pseudocodeLines", Prompts.numbered(pseudocode));
        data.put("language", code.getLanguage());
        data.put("code", code.getSource());
        return llm.ask(userId, new LlmGateway.Task<>("Code review", "code-review", prompts.system(TASK), prompts.data(data), true,
                AiAnswers.CodeReview.class,
                r -> r.estimatedTime().isBlank() ? Optional.of("estimatedTime is empty.") : Optional.empty()));
    }
}
