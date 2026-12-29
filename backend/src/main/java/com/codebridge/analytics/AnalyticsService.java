package com.codebridge.analytics;

import com.codebridge.agent.RecommendationEngine;
import com.codebridge.analytics.AnalyticsDtos.*;
import com.codebridge.configuration.CodeBridgeProperties;
import com.codebridge.evaluation.FinalEvaluation;
import com.codebridge.evaluation.FinalEvaluationRepository;
import com.codebridge.evaluation.ReasoningEvaluation;
import com.codebridge.evaluation.ReasoningEvaluationRepository;
import com.codebridge.execution.CodeSubmission;
import com.codebridge.execution.CodeSubmissionRepository;
import com.codebridge.learning.*;
import com.codebridge.llm.AiUsageLogRepository;
import com.codebridge.llm.LlmGateway;
import com.codebridge.problems.Problem;
import com.codebridge.problems.ProblemRepository;
import com.codebridge.users.UserService;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Every number is calculated from stored activity of one student. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsService {
    private static final Set<SessionEvent.Type> LEARNING = Set.of(SessionEvent.Type.PSEUDOCODE_SUBMITTED,
            SessionEvent.Type.CODE_SUBMITTED, SessionEvent.Type.SOLUTION_EXPLAINED, SessionEvent.Type.WHAT_IF_ANSWERED);

    private final LearningSessionRepository sessions;
    private final SessionEventRepository events;
    private final PseudocodeSubmissionRepository submissions;
    private final ReasoningEvaluationRepository evaluations;
    private final CodeSubmissionRepository codeSubmissions;
    private final FinalEvaluationRepository finalEvaluations;
    private final HintRepository hints;
    private final LearningProgressRepository progress;
    private final MistakeHistoryRepository mistakes;
    private final ProblemRepository problems;
    private final AiUsageLogRepository usage;
    private final LlmGateway llm;
    private final CodeBridgeProperties properties;
    private final RecommendationEngine recommendations;
    private final UserService users;

    public Dashboard dashboard(Long userId, ZoneId zone) {
        var all = sessions.findByUserIdOrderByUpdatedAtDesc(userId);
        var titles = problemsOf(all);
        var open = all.stream().filter(s -> s.getState() != SessionState.COMPLETED).limit(3)
                .map(s -> {
                    var p = titles.get(s.getProblemId());
                    return new OpenSession(s.getId(), p.getId(), p.getTitle(), p.getTopic(), p.getDifficulty(), s.getState(), s.getUpdatedAt());
                }).toList();
        var activity = events.activityOf(userId, Limit.of(500));
        return new Dashboard(users.profile(userId).getDisplayName(), totals(userId, all, activity, zone), days(activity, zone, 7),
                topics(userId), mistakes(userId).stream().limit(4).toList(),
                activity.stream().limit(8).map(a -> new ActivityView(a.getSessionId(), a.getProblemTitle(), a.getType(), a.getDetail(), a.getCreatedAt())).toList(),
                open, recommendations.recommend(userId, 3));
    }

    public Analytics analytics(Long userId, ZoneId zone) {
        var all = sessions.findByUserIdOrderByUpdatedAtDesc(userId);
        var titles = problemsOf(all);
        var activity = events.activityOf(userId, Limit.of(2000));
        var reasoning = new ArrayList<ScorePoint>();
        var history = new ArrayList<HistoryRow>();
        var hintCount = hints.ofUser(userId).stream().collect(Collectors.groupingBy(Hint::getSessionId, Collectors.counting()));
        var code = codeSubmissions.submissionsOf(userId).stream().collect(Collectors.groupingBy(CodeSubmission::getSessionId));
        var finals = finalEvaluations.ofUser(userId).stream().collect(Collectors.toMap(FinalEvaluation::getSessionId, Function.identity(), (a, b) -> b));
        for (var s : all) {
            var p = titles.get(s.getProblemId());
            var attempts = submissions.findBySessionIdOrderByAttemptNo(s.getId()).stream()
                    .collect(Collectors.toMap(PseudocodeSubmission::getId, PseudocodeSubmission::getAttemptNo));
            var scored = evaluations.ofSession(s.getId());
            scored.forEach(e -> reasoning.add(new ScorePoint(e.getCreatedAt(), p.getTitle(), attempts.get(e.getSubmissionId()), e.getScore())));
            var last = finals.get(s.getId());
            history.add(new HistoryRow(s.getId(), p.getTitle(), p.getTopic(), p.getDifficulty(), s.getState(), attempts.size(),
                    scored.isEmpty() ? null : scored.getFirst().getScore(),
                    scored.stream().map(ReasoningEvaluation::getScore).max(Integer::compare).orElse(null),
                    code.getOrDefault(s.getId(), List.of()).size(), last == null ? null : last.getImplementationScore(),
                    hintCount.getOrDefault(s.getId(), 0L).intValue(), s.getSolvedAt() != null,
                    s.getSolutionRevealedAt() != null && (s.getSolvedAt() == null || s.getSolutionRevealedAt().isBefore(s.getSolvedAt())),
                    s.getUpdatedAt()));
        }
        reasoning.sort(java.util.Comparator.comparing(ScorePoint::at));
        var bySession = all.stream().collect(Collectors.toMap(LearningSession::getId, s -> titles.get(s.getProblemId()).getTitle()));
        var runs = code.values().stream().flatMap(List::stream).sorted(java.util.Comparator.comparing(CodeSubmission::getId))
                .map(c -> new SubmissionPoint(c.getCreatedAt(), bySession.get(c.getSessionId()), c.getPassed(), c.getTotal())).toList();
        return new Analytics(totals(userId, all, activity, zone), days(activity, zone, 28), topics(userId), reasoning, runs, history);
    }

    /**
     * Reasoning accuracy is the average of the best reasoning score per problem.
     * Implementation accuracy is the share of submissions that passed every test.
     */
    private Totals totals(Long userId, List<LearningSession> all, List<SessionEventRepository.Activity> activity, ZoneId zone) {
        var best = evaluations.bestScores(userId).stream().mapToInt(ReasoningEvaluationRepository.SessionScore::getScore).average();
        var code = codeSubmissions.submissionsOf(userId);
        Integer accuracy = code.isEmpty() ? null
                : (int) Math.round(100.0 * code.stream().filter(c -> c.getPassed() == c.getTotal()).count() / code.size());
        var dates = activity.stream().filter(a -> LEARNING.contains(a.getType()))
                .map(a -> a.getCreatedAt().atZone(zone).toLocalDate()).collect(Collectors.toSet());
        return new Totals(all.size(), (int) all.stream().filter(s -> s.getSolvedAt() != null).count(),
                streak(dates, LocalDate.now(zone)), best.isPresent() ? (int) Math.round(best.getAsDouble()) : null, accuracy,
                hints.ofUser(userId).size());
    }

    /** Days in a row with learning activity. A streak is still alive when today has no activity yet. */
    static int streak(Set<LocalDate> activeDays, LocalDate today) {
        var day = activeDays.contains(today) ? today : today.minusDays(1);
        int count = 0;
        while (activeDays.contains(day)) {
            count++;
            day = day.minusDays(1);
        }
        return count;
    }

    private List<DayActivity> days(List<SessionEventRepository.Activity> activity, ZoneId zone, int count) {
        var byDay = activity.stream().collect(Collectors.groupingBy(a -> a.getCreatedAt().atZone(zone).toLocalDate()));
        var today = LocalDate.now(zone);
        var result = new ArrayList<DayActivity>();
        for (int i = count - 1; i >= 0; i--) {
            var day = today.minusDays(i);
            var list = byDay.getOrDefault(day, List.of());
            result.add(new DayActivity(day, count(list, SessionEvent.Type.PSEUDOCODE_SUBMITTED),
                    count(list, SessionEvent.Type.CODE_SUBMITTED), count(list, SessionEvent.Type.SOLVED)));
        }
        return result;
    }

    private static int count(List<SessionEventRepository.Activity> list, SessionEvent.Type type) {
        return (int) list.stream().filter(a -> a.getType() == type).count();
    }

    public List<TopicProgress> topics(Long userId) {
        return progress.findByUserIdOrderByTopic(userId).stream().map(p -> new TopicProgress(p.getTopic(), p.getTopic().label(),
                p.getAttempted(), p.getSolved(), p.getAverageReasoning(), p.getHintsUsed(), p.getMastery())).toList();
    }

    public List<MistakeView> mistakes(Long userId) {
        var list = mistakes.findByUserIdOrderByOccurrencesDescLastSeenAtDesc(userId);
        var titles = problems.findAllById(list.stream().map(MistakeHistory::getLastProblemId).filter(Objects::nonNull).toList()).stream()
                .collect(Collectors.toMap(Problem::getId, Problem::getTitle));
        return list.stream().map(m -> new MistakeView(m.getCategory(), m.getCategory().label(), m.getCategory().tip(),
                m.getOccurrences(), m.getCorrected(), m.getLastProblemId(),
                m.getLastProblemId() == null ? null : titles.get(m.getLastProblemId()), m.getLastSeenAt(),
                m.getCategory().practiceTopics().stream().sorted().map(Enum::name).toList())).toList();
    }

    /** everyone is only passed as true for administrators. */
    public Usage usage(Long userId, boolean everyone, int days) {
        var rows = usage.summarize(everyone ? 0L : userId, Instant.now().minus(Duration.ofDays(days))).stream()
                .map(r -> new UsageRow(r.getOperation(), r.getModel(), r.getRequests(), r.getCached(), r.getErrors(), r.getInputTokens(),
                        r.getOutputTokens(), r.getCost(), r.getAverageLatencyMs() == null ? null : (int) Math.round(r.getAverageLatencyMs()))).toList();
        long requests = rows.stream().mapToLong(UsageRow::requests).sum();
        var timed = rows.stream().filter(r -> r.averageLatencyMs() != null).toList();
        long answered = timed.stream().mapToLong(r -> r.requests() - r.errors()).sum();
        Integer latency = answered == 0 ? null
                : (int) (timed.stream().mapToLong(r -> r.averageLatencyMs() * (r.requests() - r.errors())).sum() / answered);
        return new Usage(llm.isConfigured(), llm.providerName(), llm.model(), properties.ai().hasPrices(), requests,
                rows.stream().mapToLong(UsageRow::cached).sum(), rows.stream().mapToLong(UsageRow::errors).sum(),
                sum(rows, UsageRow::inputTokens), sum(rows, UsageRow::outputTokens),
                rows.stream().map(UsageRow::estimatedCost).filter(Objects::nonNull).reduce(BigDecimal::add).orElse(null), latency,
                usage.tokensSince(userId, Instant.now().minus(Duration.ofDays(1))), properties.ai().dailyTokenLimit(), rows);
    }

    private static Long sum(List<UsageRow> rows, Function<UsageRow, Long> field) {
        return rows.stream().map(field).filter(Objects::nonNull).reduce(Long::sum).orElse(null);
    }

    private Map<Long, Problem> problemsOf(List<LearningSession> list) {
        return problems.findAllById(list.stream().map(LearningSession::getProblemId).toList()).stream()
                .collect(Collectors.toMap(Problem::getId, Function.identity()));
    }
}
