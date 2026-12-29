package com.codebridge.learning;

import com.codebridge.agent.NextAction;
import com.codebridge.evaluation.EvaluationDtos.*;
import com.codebridge.evaluation.MistakeCategory;
import com.codebridge.execution.ExecutionDtos.SubmissionResponse;
import com.codebridge.execution.Language;
import com.codebridge.problems.ContentSource;
import com.codebridge.problems.ProblemDtos.AnalysisResponse;
import com.codebridge.problems.ProblemDtos.ProblemDetail;
import com.codebridge.users.SkillLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class LearningDtos {
    private LearningDtos() {}

    public record StartRequest(@NotNull Long problemId) {}

    public record AnalyzeRequest(@NotNull @Size(max = 3000) String clarification) {}

    public record PseudocodeRequest(@NotBlank @Size(min = 10, max = 8000, message = "Write between 10 and 8000 characters") String content) {}

    /** Send only the parts that changed. */
    public record DraftRequest(@Size(max = 8000) String pseudocode, Language language, @Size(max = 50000) String source) {}

    public record MentorRequest(@NotBlank @Size(max = 2000) String message) {}

    public record MentorMessageView(MentorMessage.Author author, String content, Instant createdAt) {
        static MentorMessageView of(MentorMessage m) {
            return new MentorMessageView(m.getAuthor(), m.getContent(), m.getCreatedAt());
        }
    }

    /** evaluation is null when the attempt was saved but could not be checked. */
    public record AttemptView(int attemptNo, String content, Instant createdAt, ReasoningView evaluation) {}

    public record HintView(Long id, int level, MistakeCategory category, String content, String levelReason,
                           ContentSource source, Instant createdAt) {
        static HintView of(Hint h) {
            return new HintView(h.getId(), h.getLevel(), h.getCategory(), h.getContent(), h.getLevelReason(), h.getSource(), h.getCreatedAt());
        }
    }

    /** Everything that the workspace needs. */
    public record SessionView(Long id, SessionState state, NextAction nextAction, ProblemDetail problem, AnalysisResponse analysis,
                              SkillLevel skillLevel, Language language, String pseudocodeDraft, Map<Language, String> codeDrafts,
                              Map<Language, String> starterCode, boolean exploratory, String exploratoryReason,
                              boolean canRevealSolution, boolean solutionRevealed, boolean hasReferenceSolution, Instant solvedAt,
                              boolean aiConfigured, boolean executionConfigured, List<AttemptView> attempts, List<HintView> hints,
                              SubmissionResponse lastSubmission, FinalView finalEvaluation) {}

    public record SolutionResponse(Language language, String source) {}

    public record WhatIfResponse(List<String> questions, List<WhatIfView> answers) {}

    /** One step in the reasoning evolution timeline. Fields that do not apply are null or empty. */
    public record TimelineItem(String kind, Instant at, String title, String content, Integer score, Integer scoreChange,
                               List<String> issues, List<String> fixed, List<String> improvements) {}
}
