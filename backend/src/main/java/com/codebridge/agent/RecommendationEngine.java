package com.codebridge.agent;

import com.codebridge.analytics.LearningProgress;
import com.codebridge.analytics.LearningProgressRepository;
import com.codebridge.analytics.MistakeHistory;
import com.codebridge.analytics.MistakeHistoryRepository;
import com.codebridge.evaluation.ReasoningEvaluationRepository;
import com.codebridge.learning.HintRepository;
import com.codebridge.learning.LearningSession;
import com.codebridge.learning.LearningSessionRepository;
import com.codebridge.problems.Difficulty;
import com.codebridge.problems.Problem;
import com.codebridge.problems.ProblemRepository;
import com.codebridge.problems.Topic;
import com.codebridge.users.SkillLevel;
import com.codebridge.users.UserProfile;
import com.codebridge.users.UserService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Agent component 10. Picks the next problems with fixed point rules. There is no trained model behind it. */
@Component
@RequiredArgsConstructor
public class RecommendationEngine {
    private final ProblemRepository problems;
    private final LearningSessionRepository sessions;
    private final LearningProgressRepository progress;
    private final MistakeHistoryRepository mistakes;
    private final HintRepository hints;
    private final ReasoningEvaluationRepository evaluations;
    private final UserService users;

    public record Recommendation(Long problemId, String title, Topic topic, Difficulty difficulty, int points, List<String> reasons) {}

    /** What the rules look at. Kept separate from the database so that it is easy to test. */
    public record Profile(Difficulty target, Map<Topic, LearningProgress> progress, List<MistakeHistory> openMistakes,
                          List<String> preferredTopics) {}

    @Transactional(readOnly = true)
    public List<Recommendation> recommend(Long userId, int count) {
        var all = sessions.findByUserIdOrderByUpdatedAtDesc(userId);
        var solved = all.stream().filter(s -> s.getSolvedAt() != null).map(LearningSession::getProblemId).collect(Collectors.toSet());
        UserProfile user = users.profile(userId);
        var profile = new Profile(targetDifficulty(userId, user.getSkillLevel(), all),
                progress.findByUserIdOrderByTopic(userId).stream().collect(Collectors.toMap(LearningProgress::getTopic, Function.identity())),
                mistakes.findByUserIdOrderByOccurrencesDescLastSeenAtDesc(userId).stream()
                        .filter(m -> m.getOccurrences() > m.getCorrected()).limit(3).toList(),
                user.getPreferredTopics());
        return problems.findByOwnerIdIsNullAndPublishedTrue().stream().filter(p -> !solved.contains(p.getId()))
                .map(p -> rate(p, profile))
                .sorted(Comparator.comparingInt(Recommendation::points).reversed().thenComparing(Recommendation::problemId))
                .limit(count).toList();
    }

    static Recommendation rate(Problem p, Profile profile) {
        int points = 0;
        var reasons = new ArrayList<String>();
        var topic = profile.progress().get(p.getTopic());
        if (topic != null && topic.getMastery() < 60) {
            points += 3;
            reasons.add("Your mastery of " + p.getTopic().label().toLowerCase() + " is " + topic.getMastery() + "%");
        } else if (topic == null) {
            points += 1;
            reasons.add("A topic you have not tried yet");
        }
        for (var m : profile.openMistakes()) {
            if (m.getCategory().practiceTopics().contains(p.getTopic())) {
                points += 3;
                reasons.add("Good practice for: " + m.getCategory().label().toLowerCase());
                break;
            }
        }
        if (profile.preferredTopics().contains(p.getTopic().name())) {
            points += 2;
            reasons.add("One of your preferred topics");
        }
        int distance = Math.abs(p.getDifficulty().ordinal() - profile.target().ordinal());
        points += 4 - 3 * distance;
        if (distance == 0) {
            reasons.add("Fits your current level");
        }
        return new Recommendation(p.getId(), p.getTitle(), p.getTopic(), p.getDifficulty(), points, reasons);
    }

    /** Starts from the chosen skill level and moves one step after looking at the last three problems. */
    private Difficulty targetDifficulty(Long userId, SkillLevel skill, List<LearningSession> newestFirst) {
        int target = skill.ordinal();
        var recent = newestFirst.stream().limit(3).toList();
        if (recent.size() == 3) {
            var best = evaluations.bestScores(userId).stream().collect(Collectors.toMap(
                    ReasoningEvaluationRepository.SessionScore::getSessionId, ReasoningEvaluationRepository.SessionScore::getScore));
            var hintCount = hints.ofUser(userId).stream().collect(Collectors.groupingBy(h -> h.getSessionId(), Collectors.counting()));
            boolean strong = recent.stream().allMatch(s -> s.getSolvedAt() != null
                    && best.getOrDefault(s.getId(), 0) >= 80 && hintCount.getOrDefault(s.getId(), 0L) <= 1);
            boolean struggling = recent.stream().filter(s -> s.getSolvedAt() == null
                    || hintCount.getOrDefault(s.getId(), 0L) >= 3).count() >= 2;
            target += strong ? 1 : struggling ? -1 : 0;
        }
        return Difficulty.values()[Math.max(0, Math.min(target, 2))];
    }
}
