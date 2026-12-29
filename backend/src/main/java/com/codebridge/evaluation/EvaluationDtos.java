package com.codebridge.evaluation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class EvaluationDtos {
    private EvaluationDtos() {}

    public record ErrorView(MistakeCategory category, String categoryLabel, Severity severity, String pseudocodeStep,
                            String description, String guidance) {
        static ErrorView of(LogicalError e) {
            return new ErrorView(e.getCategory(), e.getCategory().label(), e.getSeverity(), e.getPseudocodeStep(),
                    e.getDescription(), e.getGuidance());
        }
    }

    public record CounterexampleView(Long id, MistakeCategory category, String categoryLabel, String input,
                                     String expectedOutput, String predictedOutput, String pseudocodeStep,
                                     String explanation, String guidance, Verification verification, String verificationNote) {
        public static CounterexampleView of(Counterexample c) {
            return new CounterexampleView(c.getId(), c.getCategory(), c.getCategory().label(), c.getInput(),
                    c.getExpectedOutput(), c.getPredictedOutput(), c.getPseudocodeStep(), c.getExplanation(), c.getGuidance(),
                    c.getVerification(), c.getVerificationNote());
        }
    }

    public record ScorePart(String name, int weight, int score, String meaning) {}

    public record ReasoningView(ReasoningStatus status, int score, List<ScorePart> parts, int confidence,
                                List<String> strengths, List<ErrorView> errors, List<String> missingRequirements,
                                List<CounterexampleView> counterexamples, List<String> improvements, String nextAction,
                                boolean implementationReady, String limitations) {
        public static ReasoningView of(ReasoningEvaluation e, List<LogicalError> errors, List<Counterexample> examples) {
            int[] scores = {e.getLogicScore(), e.getCompletenessScore(), e.getEdgeCaseScore(), e.getDataStructureScore(), e.getTerminationScore()};
            var parts = new java.util.ArrayList<ScorePart>();
            for (int i = 0; i < scores.length; i++) {
                var rule = ScoringRubric.REASONING.get(i);
                parts.add(new ScorePart(rule.name(), rule.weight(), scores[i], rule.meaning()));
            }
            return new ReasoningView(e.getStatus(), e.getScore(), parts, e.getConfidence(), e.getStrengths(),
                    errors.stream().map(ErrorView::of).toList(), e.getMissingRequirements(),
                    examples.stream().map(CounterexampleView::of).toList(), e.getImprovements(), e.getNextAction(),
                    e.getStatus() == ReasoningStatus.READY, e.getLimitations());
        }
    }

    /** Fields that come from the AI are null or empty while aiReviewed is false. */
    public record FinalView(Long id, Long submissionId, int passPercentage, Integer reasoningScore, boolean aiReviewed,
                            Integer implementationScore, Integer readabilityScore, Integer qualityScore,
                            Integer consistencyScore, String consistencyNote, boolean approachDiffers,
                            boolean approachAcknowledged, String estimatedTime, String estimatedSpace,
                            String complexityNote, String expectedComplexity, Integer slowestTestMs, Integer peakMemoryKb,
                            List<String> potentialIssues, List<String> suggestions, String summary,
                            List<ScoringRubric.Part> rubric, Instant createdAt) {}

    public record ExplanationRequest(@NotBlank @Size(max = 2000) String whyItWorks,
                                     @NotBlank @Size(max = 1000) String dataStructure,
                                     @NotBlank @Size(max = 2000) String edgeCases,
                                     @NotBlank @Size(max = 1000) String complexity) {}

    public record ExplanationView(String whyItWorks, String dataStructure, String edgeCases, String complexity,
                                  Understanding understanding, String feedback, List<String> gaps, Instant createdAt) {
        public static ExplanationView of(SolutionExplanation e) {
            return new ExplanationView(e.getWhyItWorks(), e.getDataStructure(), e.getEdgeCases(), e.getComplexity(),
                    e.getUnderstanding(), e.getFeedback(), e.getGaps(), e.getCreatedAt());
        }
    }

    public record WhatIfRequest(@NotBlank @Size(max = 300) String question, @NotBlank @Size(max = 2000) String answer) {}

    public record WhatIfView(String question, String answer, Understanding understanding, String feedback, Instant createdAt) {
        public static WhatIfView of(WhatIfAnswer a) {
            return new WhatIfView(a.getQuestion(), a.getAnswer(), a.getUnderstanding(), a.getFeedback(), a.getCreatedAt());
        }
    }
}
