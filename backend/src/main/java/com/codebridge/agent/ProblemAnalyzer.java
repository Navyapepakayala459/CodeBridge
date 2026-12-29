package com.codebridge.agent;

import com.codebridge.common.Texts;
import com.codebridge.llm.LlmGateway;
import com.codebridge.problems.ContentSource;
import com.codebridge.problems.Problem;
import com.codebridge.problems.ProblemAnalysis;
import com.codebridge.problems.ProblemAnalysisRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Agent component 1. Library problems have a curated analysis. Custom problems are analysed by the AI. */
@Component
@RequiredArgsConstructor
public class ProblemAnalyzer {
    private static final String TASK = """
            Analyse the programming problem. Extract the objective, input attributes, output requirements, constraints, \
            programming concepts, edge cases, possible data structures and the expected complexity.
            - Do not describe the algorithm.
            - Only list constraints that the statement or the student's clarifications give. Never invent requirements.
            - Set needsClarification to true when the statement is ambiguous, incomplete or contradicts its samples in a \
            way that changes the correct answer. Then ask at most 4 short questions. Otherwise leave the questions empty.
            """;

    private final LlmGateway llm;
    private final Prompts prompts;
    private final ProblemAnalysisRepository analyses;

    public Optional<ProblemAnalysis> stored(Long problemId) {
        return analyses.findByProblemId(problemId);
    }

    public ProblemAnalysis analyze(Long userId, Problem problem) {
        var existing = stored(problem.getId());
        if (problem.isLibrary() && existing.isPresent()) {
            return existing.get();
        }
        var answer = llm.ask(userId, new LlmGateway.Task<>("Problem analysis", "problem-analysis", prompts.system(TASK),
                prompts.data(prompts.problem(problem, false)), true, AiAnswers.Analysis.class,
                a -> a.needsClarification() && a.clarifyingQuestions().isEmpty()
                        ? Optional.of("needsClarification is true but there are no questions.") : Optional.empty()));
        var a = existing.orElseGet(ProblemAnalysis::new);
        a.setProblemId(problem.getId());
        a.setSource(ContentSource.AI);
        a.setObjective(answer.objective());
        a.setInputAttributes(answer.inputAttributes());
        a.setOutputRequirements(answer.outputRequirements());
        a.setConstraintsFound(answer.constraints());
        a.setConcepts(answer.concepts());
        a.setEdgeCases(answer.edgeCases());
        a.setDataStructures(answer.dataStructures());
        a.setExpectedComplexity(Texts.limit(answer.expectedComplexity(), 250));
        a.setNeedsClarification(answer.needsClarification());
        a.setClarifyingQuestions(answer.needsClarification() ? answer.clarifyingQuestions() : List.of());
        return analyses.save(a);
    }
}
