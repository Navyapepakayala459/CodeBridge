package com.codebridge.agent;

import com.codebridge.evaluation.EvaluationDtos.ExplanationRequest;
import com.codebridge.llm.LlmGateway;
import com.codebridge.problems.Problem;
import java.util.LinkedHashMap;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Gives feedback on "Explain your solution" and "What if" answers. */
@Component
@RequiredArgsConstructor
public class UnderstandingCoach {
    private static final String RULES = """
            - STRONG: correct and complete. PARTIAL: mostly right with a gap. WEAK: wrong, off topic or too vague.
            - Be fair to short but correct answers. Judge the answer against the student's own code.
            - Feedback is 1 to 4 sentences. Say what is right first. List gaps as short points. No full solutions.
            """;
    private static final String EXPLAIN = "The student solved the problem and now explains the solution: why it works, which data "
            + "structure is used, how edge cases are handled, and time and space complexity. Assess the understanding.\n" + RULES;
    private static final String WHAT_IF = "The student solved the problem and answers a follow-up question about a changed "
            + "situation. Assess the answer.\n" + RULES;

    private final LlmGateway llm;
    private final Prompts prompts;

    public AiAnswers.UnderstandingCheck explanation(Long userId, Problem problem, String code, ExplanationRequest answer) {
        var data = prompts.problem(problem, false);
        data.put("code", code);
        var parts = new LinkedHashMap<String, String>();
        parts.put("whyItWorks", answer.whyItWorks());
        parts.put("dataStructure", answer.dataStructure());
        parts.put("edgeCases", answer.edgeCases());
        parts.put("complexity", answer.complexity());
        data.put("studentExplanation", parts);
        return ask(userId, "Explanation feedback", EXPLAIN, prompts.data(data));
    }

    public AiAnswers.UnderstandingCheck whatIf(Long userId, Problem problem, String code, String question, String answer) {
        var data = prompts.problem(problem, false);
        data.put("code", code);
        data.put("question", question);
        data.put("studentAnswer", answer);
        return ask(userId, "What-if feedback", WHAT_IF, prompts.data(data));
    }

    private AiAnswers.UnderstandingCheck ask(Long userId, String operation, String task, String data) {
        return llm.ask(userId, new LlmGateway.Task<>(operation, "understanding", prompts.system(task), data, true,
                AiAnswers.UnderstandingCheck.class, a -> a.feedback().isBlank() ? Optional.of("feedback is empty.") : Optional.empty()));
    }
}
