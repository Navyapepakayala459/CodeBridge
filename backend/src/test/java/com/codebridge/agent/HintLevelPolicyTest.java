package com.codebridge.agent;

import static org.assertj.core.api.Assertions.assertThat;

import com.codebridge.agent.HintLevelPolicy.Situation;
import com.codebridge.evaluation.MistakeCategory;
import com.codebridge.problems.Difficulty;
import com.codebridge.users.SkillLevel;
import org.junit.jupiter.api.Test;

class HintLevelPolicyTest {
    private static int level(SkillLevel skill, Difficulty d, int failed, MistakeCategory c, int soFar, boolean repeated) {
        return HintLevelPolicy.decide(new Situation(skill, d, failed, c, soFar, repeated)).level();
    }

    @Test
    void firstHintIsConceptual() {
        assertThat(level(SkillLevel.BEGINNER, Difficulty.EASY, 0, null, 0, false)).isEqualTo(1);
        assertThat(level(SkillLevel.ADVANCED, Difficulty.HARD, 0, null, 0, false)).isEqualTo(1);
    }

    @Test
    void beginnersAndRepeatedMistakesGetMoreHelp() {
        var c = MistakeCategory.INCOMPLETE_LOGIC;
        assertThat(level(SkillLevel.INTERMEDIATE, Difficulty.EASY, 1, c, 0, false)).isEqualTo(1);
        assertThat(level(SkillLevel.BEGINNER, Difficulty.EASY, 1, c, 0, false)).isEqualTo(2);
        assertThat(level(SkillLevel.BEGINNER, Difficulty.EASY, 1, c, 0, true)).isEqualTo(3);
        assertThat(level(SkillLevel.BEGINNER, Difficulty.HARD, 4, c, 0, true)).isEqualTo(4);
    }

    @Test
    void askingAgainGoesUpOneStepAtATime() {
        assertThat(level(SkillLevel.ADVANCED, Difficulty.EASY, 0, null, 1, false)).isEqualTo(2);
        assertThat(level(SkillLevel.ADVANCED, Difficulty.EASY, 0, null, 4, false)).isEqualTo(4);
    }

    @Test
    void smallSlipsDoNotGetScaffoldingEarly() {
        assertThat(level(SkillLevel.BEGINNER, Difficulty.EASY, 2, MistakeCategory.OFF_BY_ONE, 3, true)).isEqualTo(3);
        assertThat(level(SkillLevel.BEGINNER, Difficulty.EASY, 4, MistakeCategory.OFF_BY_ONE, 3, true)).isEqualTo(4);
    }
}
