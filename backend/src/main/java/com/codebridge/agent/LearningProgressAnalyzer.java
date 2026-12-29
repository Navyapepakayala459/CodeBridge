package com.codebridge.agent;

import com.codebridge.analytics.LearningProgress;
import com.codebridge.analytics.LearningProgressRepository;
import com.codebridge.analytics.MistakeHistory;
import com.codebridge.analytics.MistakeHistoryRepository;
import com.codebridge.evaluation.LogicalError;
import com.codebridge.evaluation.MistakeCategory;
import com.codebridge.evaluation.ReasoningEvaluationRepository;
import com.codebridge.learning.HintRepository;
import com.codebridge.learning.LearningSession;
import com.codebridge.learning.LearningSessionRepository;
import com.codebridge.problems.Problem;
import com.codebridge.problems.ProblemRepository;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Agent component 7. Updates the learning profile from stored activity. */
@Component
@RequiredArgsConstructor
public class LearningProgressAnalyzer {
    private final LearningProgressRepository progress;
    private final MistakeHistoryRepository mistakes;
    private final LearningSessionRepository sessions;
    private final ReasoningEvaluationRepository evaluations;
    private final HintRepository hints;
    private final ProblemRepository problems;

    /** Counts a mistake when it appears, and counts it as corrected when the next attempt no longer has it. */
    @Transactional
    public void recordMistakes(Long userId, Long problemId, List<LogicalError> before, List<LogicalError> now) {
        var old = before.stream().map(LogicalError::getCategory).collect(Collectors.toSet());
        var current = now.stream().map(LogicalError::getCategory).collect(Collectors.toSet());
        for (var category : current) {
            if (!old.contains(category)) {
                var m = mistakes.findByUserIdAndCategory(userId, category).orElseGet(() -> newHistory(userId, category));
                m.setOccurrences(m.getOccurrences() + 1);
                m.setLastProblemId(problemId);
                m.setLastSeenAt(Instant.now());
                mistakes.save(m);
            }
        }
        for (var category : old) {
            if (!current.contains(category)) {
                mistakes.findByUserIdAndCategory(userId, category).ifPresent(m -> m.setCorrected(m.getCorrected() + 1));
            }
        }
    }

    private static MistakeHistory newHistory(Long userId, MistakeCategory category) {
        var m = new MistakeHistory();
        m.setUserId(userId);
        m.setCategory(category);
        return m;
    }

    /** True when this kind of mistake was seen more than once, in any problem. */
    @Transactional(readOnly = true)
    public boolean isRepeated(Long userId, MistakeCategory category) {
        return mistakes.findByUserIdAndCategory(userId, category).filter(m -> m.getOccurrences() > 1).isPresent();
    }

    /** Recalculates one topic from the stored sessions, so the numbers can never drift away from the facts. */
    @Transactional
    public void refresh(Long userId, Problem problem) {
        var all = sessions.findByUserIdOrderByUpdatedAtDesc(userId);
        var topics = problems.findAllById(all.stream().map(LearningSession::getProblemId).toList()).stream()
                .collect(Collectors.toMap(Problem::getId, Problem::getTopic));
        var ofTopic = all.stream().filter(s -> topics.get(s.getProblemId()) == problem.getTopic()).toList();
        var best = evaluations.bestScores(userId).stream().collect(Collectors.toMap(
                ReasoningEvaluationRepository.SessionScore::getSessionId, ReasoningEvaluationRepository.SessionScore::getScore));
        var ids = ofTopic.stream().map(LearningSession::getId).collect(Collectors.toSet());
        var scores = ofTopic.stream().filter(s -> best.containsKey(s.getId())).mapToInt(s -> best.get(s.getId())).average();
        int solved = (int) ofTopic.stream().filter(s -> s.getSolvedAt() != null).count();
        Integer average = scores.isPresent() ? (int) Math.round(scores.getAsDouble()) : null;

        var row = progress.findByUserIdAndTopic(userId, problem.getTopic()).orElseGet(LearningProgress::new);
        row.setUserId(userId);
        row.setTopic(problem.getTopic());
        row.setAttempted(ofTopic.size());
        row.setSolved(solved);
        row.setAverageReasoning(average);
        row.setHintsUsed((int) hints.ofUser(userId).stream().filter(h -> ids.contains(h.getSessionId())).count());
        row.setMastery(mastery(ofTopic.size(), solved, average));
        progress.save(row);
    }

    /**
     * 60 percent solve rate and 40 percent reasoning score. It is scaled down until three problems were tried, because
     * one solved problem does not show mastery. Hints do not reduce it.
     */
    public static int mastery(int attempted, int solved, Integer averageReasoning) {
        if (attempted == 0) {
            return 0;
        }
        double solveRate = 100.0 * solved / attempted;
        double base = averageReasoning == null ? solveRate : 0.6 * solveRate + 0.4 * averageReasoning;
        return (int) Math.round(base * Math.min(attempted, 3) / 3);
    }
}
