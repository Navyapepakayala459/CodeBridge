package com.codebridge.analytics;

import com.codebridge.agent.RecommendationEngine.Recommendation;
import com.codebridge.evaluation.MistakeCategory;
import com.codebridge.learning.SessionEvent;
import com.codebridge.learning.SessionState;
import com.codebridge.problems.Difficulty;
import com.codebridge.problems.Topic;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    /** Accuracy values are null until there is something to measure. */
    public record Totals(int attempted, int solved, int streakDays, Integer reasoningAccuracy, Integer implementationAccuracy,
                         int hintsUsed) {}

    public record DayActivity(LocalDate date, int reasoningAttempts, int codeSubmissions, int solved) {}

    public record TopicProgress(Topic topic, String label, int attempted, int solved, Integer averageReasoning, int hintsUsed, int mastery) {}

    public record MistakeView(MistakeCategory category, String label, String tip, int occurrences, int corrected,
                              Long lastProblemId, String lastProblemTitle, Instant lastSeenAt, List<String> practiceTopics) {}

    public record ActivityView(Long sessionId, String problemTitle, SessionEvent.Type type, String detail, Instant at) {}

    public record OpenSession(Long sessionId, Long problemId, String title, Topic topic, Difficulty difficulty, SessionState state,
                              Instant updatedAt) {}

    public record Dashboard(String displayName, Totals totals, List<DayActivity> week, List<TopicProgress> topics,
                            List<MistakeView> mistakes, List<ActivityView> activity, List<OpenSession> continueLearning,
                            List<Recommendation> recommendations) {}

    public record ScorePoint(Instant at, String problemTitle, int attemptNo, int score) {}

    public record SubmissionPoint(Instant at, String problemTitle, int passed, int total) {}

    public record HistoryRow(Long sessionId, String title, Topic topic, Difficulty difficulty, SessionState state,
                             int reasoningAttempts, Integer firstReasoningScore, Integer bestReasoningScore,
                             int codeSubmissions, Integer implementationScore, int hintsUsed, boolean solved,
                             boolean solutionRevealedBeforeSolving, Instant updatedAt) {}

    public record Analytics(Totals totals, List<DayActivity> days, List<TopicProgress> topics, List<ScorePoint> reasoning,
                            List<SubmissionPoint> submissions, List<HistoryRow> history) {}

    public record UsageRow(String operation, String model, long requests, long cached, long errors, Long inputTokens,
                           Long outputTokens, BigDecimal estimatedCost, Integer averageLatencyMs) {}

    /** estimatedCost is null when no prices are configured, and token counts are null when none were reported. */
    public record Usage(boolean configured, String provider, String model, boolean pricesConfigured, long requests, long cached,
                        long errors, Long inputTokens, Long outputTokens, BigDecimal estimatedCost, Integer averageLatencyMs,
                        long tokensToday, long dailyTokenLimit, List<UsageRow> rows) {}
}
