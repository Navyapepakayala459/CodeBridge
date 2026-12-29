package com.codebridge.evaluation;

import java.util.List;

/**
 * The published scoring rules. The AI only gives a rating for each part. The totals and the decision are computed here,
 * so the same ratings always give the same result.
 */
public final class ScoringRubric {
    public static final int READY_SCORE = 75;
    public static final int MIN_CONFIDENCE = 50;

    private ScoringRubric() {}

    public record Part(String name, int weight, String meaning) {}

    public static final List<Part> REASONING = List.of(
            new Part("Logic", 40, "Is the main idea correct?"),
            new Part("Completeness", 20, "Are all required steps written down?"),
            new Part("Edge cases", 20, "Are unusual and boundary inputs handled?"),
            new Part("Data structures", 10, "Do the chosen structures suit the task?"),
            new Part("Termination", 10, "Do all loops and recursion end at the right time?"));

    public static final List<Part> IMPLEMENTATION = List.of(
            new Part("Tests passed", 70, "Measured by running your code"),
            new Part("Readability", 15, "Rated by the AI review"),
            new Part("Quality", 15, "Rated by the AI review"));

    public static int reasoning(int logic, int completeness, int edgeCases, int dataStructures, int termination) {
        return Math.round((logic * 40 + completeness * 20 + edgeCases * 20 + dataStructures * 10 + termination * 10) / 100f);
    }

    public static int implementation(int passPercentage, int readability, int quality) {
        return Math.round((passPercentage * 70 + readability * 15 + quality * 15) / 100f);
    }

    /**
     * READY needs a good score and no serious error. The result is UNCERTAIN when the AI is not sure, or when every
     * counterexample it gave for its serious errors was refuted by the reference solution.
     */
    public static ReasoningStatus decide(int score, int confidence, boolean hasHighError, boolean evidenceRefuted) {
        if (confidence < MIN_CONFIDENCE || (hasHighError && evidenceRefuted)) {
            return ReasoningStatus.UNCERTAIN;
        }
        return score >= READY_SCORE && !hasHighError ? ReasoningStatus.READY : ReasoningStatus.NEEDS_REVISION;
    }
}
