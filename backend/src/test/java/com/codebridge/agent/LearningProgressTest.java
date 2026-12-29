package com.codebridge.agent;

import static org.assertj.core.api.Assertions.assertThat;

import com.codebridge.agent.RecommendationEngine.Profile;
import com.codebridge.analytics.LearningProgress;
import com.codebridge.analytics.MistakeHistory;
import com.codebridge.evaluation.MistakeCategory;
import com.codebridge.problems.Difficulty;
import com.codebridge.problems.Problem;
import com.codebridge.problems.Topic;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LearningProgressTest {
    @Test
    void masteryNeedsSeveralProblems() {
        assertThat(LearningProgressAnalyzer.mastery(0, 0, null)).isZero();
        assertThat(LearningProgressAnalyzer.mastery(1, 1, 100)).isEqualTo(33);
        assertThat(LearningProgressAnalyzer.mastery(3, 3, 90)).isEqualTo(96);
        assertThat(LearningProgressAnalyzer.mastery(4, 2, null)).isEqualTo(50);
    }

    @Test
    void recommendsWeakTopicsAndOpenMistakesFirst() {
        var weak = new LearningProgress();
        weak.setTopic(Topic.LOOPS);
        weak.setMastery(20);
        var mistake = new MistakeHistory();
        mistake.setCategory(MistakeCategory.OFF_BY_ONE);
        var profile = new Profile(Difficulty.EASY, Map.of(Topic.LOOPS, weak), List.of(mistake), List.of());
        var loops = RecommendationEngine.rate(problem(Topic.LOOPS, Difficulty.EASY), profile);
        var queues = RecommendationEngine.rate(problem(Topic.QUEUES, Difficulty.EASY), profile);
        var hard = RecommendationEngine.rate(problem(Topic.LOOPS, Difficulty.HARD), profile);
        assertThat(loops.points()).isGreaterThan(queues.points()).isGreaterThan(hard.points());
        assertThat(loops.reasons()).hasSize(3);
    }

    private static Problem problem(Topic topic, Difficulty difficulty) {
        var p = new Problem();
        p.setTopic(topic);
        p.setDifficulty(difficulty);
        return p;
    }
}
