package com.codebridge.agent;

import com.codebridge.evaluation.LogicalError;
import com.codebridge.learning.Hint;
import com.codebridge.llm.LlmException;
import com.codebridge.llm.LlmGateway;
import com.codebridge.problems.ContentSource;
import com.codebridge.problems.Problem;
import com.codebridge.users.SkillLevel;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Agent component 6. Writes a hint for the level that HintLevelPolicy chose. */
@Component
@RequiredArgsConstructor
public class HintGenerator {
    private static final String TASK = """
            Write one hint for the student at the requested level.
            - Level 1: one conceptual question that makes the student think. Do not name the error.
            - Level 2: name the logical issue and where it is. Do not say how to fix it.
            - Level 3: specific guidance about the algorithm step that is missing or wrong, without writing that step.
            - Level 4: a partial scaffold of at most 6 short lines with the key parts left as blanks written like ____. \
            Never fill the blanks.
            - Use 1 to 3 sentences for levels 1 to 3. Say something new compared with the previous hints.
            - When there is failing code, talk about the code. Otherwise talk about the pseudocode.
            """;

    private final LlmGateway llm;
    private final Prompts prompts;

    public record Request(Problem problem, SkillLevel skill, String pseudocode, String code, String codeResult,
                          List<LogicalError> errors, List<Hint> previous, int level) {}

    public record Written(int level, String content, ContentSource source) {}

    public Written write(Long userId, Request r) {
        var data = prompts.problem(r.problem(), true);
        data.put("studentLevel", r.skill());
        data.put("requestedLevel", r.level());
        data.put("pseudocodeLines", Prompts.numbered(r.pseudocode()));
        data.put("knownErrors", r.errors().stream()
                .map(e -> e.getSeverity() + " " + e.getCategory() + " at '" + e.getPseudocodeStep() + "': " + e.getDescription()).toList());
        data.put("previousHints", r.previous().stream().map(Hint::getContent).toList());
        if (r.code() != null) {
            data.put("code", r.code());
            data.put("measuredResult", r.codeResult());
        }
        try {
            var answer = llm.ask(userId, new LlmGateway.Task<>("Hint", "hint", prompts.system(TASK), prompts.data(data), false,
                    AiAnswers.HintText.class, h -> check(h.hint(), r)));
            return new Written(r.level(), answer.hint(), ContentSource.AI);
        } catch (LlmException e) {
            return curated(r).orElseThrow(() -> e);
        }
    }

    private static Optional<String> check(String hint, Request r) {
        if (hint.isBlank()) {
            return Optional.of("the hint is empty.");
        }
        if (r.previous().stream().anyMatch(p -> p.getContent().strip().equalsIgnoreCase(hint.strip()))) {
            return Optional.of("it repeats an earlier hint.");
        }
        return SolutionGuard.check(hint, r.problem().getReferenceSolution(), r.level() == 4 ? 8 : 2);
    }

    /** Library problems come with three written hints that work without the AI. */
    private static Optional<Written> curated(Request r) {
        var texts = r.problem().getCuratedHints();
        for (int i = 0; i < texts.size(); i++) {
            String text = texts.get(i);
            if (r.previous().stream().noneMatch(p -> p.getContent().equals(text))) {
                return Optional.of(new Written(i + 1, text, ContentSource.CURATED));
            }
        }
        return Optional.empty();
    }
}
