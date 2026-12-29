package com.codebridge.agent;

import com.codebridge.learning.MentorMessage;
import com.codebridge.llm.LlmGateway;
import com.codebridge.problems.Problem;
import com.codebridge.users.SkillLevel;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The chat inside the workspace. It does not see the reference solution, so it cannot leak it. */
@Component
@RequiredArgsConstructor
public class SocraticMentor {
    private static final int REMEMBERED_MESSAGES = 12;
    private static final String TASK = """
            You are the student's mentor in a chat about this one problem. Answer the last student message.
            - Prefer guiding questions. Explain programming concepts clearly when asked, with a small example from a different task.
            - Discuss the student's own pseudocode or code and refer to its lines.
            - If the student asks for the answer or for full code, kindly decline and offer the next small step.
            - If the message is about something else, bring the talk back to the problem.
            - At most 120 words. Never write more than 4 lines of code.
            """;

    private final LlmGateway llm;
    private final Prompts prompts;

    public String answer(Long userId, Problem problem, SkillLevel level, String stage, String pseudocode, String code,
                         List<MentorMessage> conversation) {
        var data = prompts.problem(problem, false);
        data.put("studentLevel", level);
        data.put("learningStage", stage);
        data.put("pseudocodeLines", Prompts.numbered(pseudocode));
        data.put("code", code);
        data.put("conversation", conversation.stream()
                .skip(Math.max(0, conversation.size() - REMEMBERED_MESSAGES))
                .map(m -> Map.of(m.getAuthor() == MentorMessage.Author.STUDENT ? "student" : "mentor", m.getContent())).toList());
        return llm.ask(userId, new LlmGateway.Task<>("Mentor chat", "mentor-reply", prompts.system(TASK), prompts.data(data), false,
                AiAnswers.MentorReply.class, r -> r.reply().isBlank() ? Optional.of("the reply is empty.")
                : SolutionGuard.check(r.reply(), problem.getReferenceSolution(), 6))).reply();
    }
}
