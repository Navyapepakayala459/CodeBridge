package com.codebridge.agent;

import com.codebridge.evaluation.MistakeCategory;
import com.codebridge.evaluation.Severity;
import com.codebridge.evaluation.Understanding;
import java.util.List;

/** Java shape of the AI answers. The matching JSON schemas are in resources/schemas. */
public final class AiAnswers {
    private AiAnswers() {}

    public record Analysis(String objective, List<String> inputAttributes, List<String> outputRequirements,
                           List<String> constraints, List<String> concepts, List<String> edgeCases,
                           List<String> dataStructures, String expectedComplexity, boolean needsClarification,
                           List<String> clarifyingQuestions) {}

    public record ErrorItem(MistakeCategory category, Severity severity, String pseudocodeStep, String description,
                            String guidance) {}

    public record Example(MistakeCategory category, String input, String expectedOutput, String predictedOutput,
                          String pseudocodeStep, String explanation, String guidance) {}

    public record Evaluation(int logicScore, int completenessScore, int edgeCaseScore, int dataStructureScore,
                             int terminationScore, int confidence, List<String> strengths, List<ErrorItem> errors,
                             List<String> missingRequirements, List<Example> counterexamples, List<String> improvements,
                             String nextAction, String limitations) {}

    public record Examples(List<Example> counterexamples) {}

    public record HintText(String hint) {}

    public record MentorReply(String reply) {}

    public record CodeReview(int readabilityScore, int qualityScore, int consistencyScore, boolean approachDiffers,
                             String consistencyNote, String estimatedTime, String estimatedSpace, String complexityNote,
                             List<String> potentialIssues, List<String> suggestions, String summary) {}

    public record UnderstandingCheck(Understanding understanding, String feedback, List<String> gaps) {}
}
