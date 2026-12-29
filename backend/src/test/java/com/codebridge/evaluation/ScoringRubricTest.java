package com.codebridge.evaluation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ScoringRubricTest {
    @Test
    void weightsAddUpTo100() {
        assertThat(ScoringRubric.REASONING.stream().mapToInt(ScoringRubric.Part::weight).sum()).isEqualTo(100);
        assertThat(ScoringRubric.IMPLEMENTATION.stream().mapToInt(ScoringRubric.Part::weight).sum()).isEqualTo(100);
        assertThat(ScoringRubric.reasoning(100, 100, 100, 100, 100)).isEqualTo(100);
        assertThat(ScoringRubric.reasoning(50, 80, 30, 95, 100)).isEqualTo(62);
        assertThat(ScoringRubric.implementation(100, 0, 0)).isEqualTo(70);
    }

    @Test
    void decidesFromScoreErrorsConfidenceAndEvidence() {
        assertThat(ScoringRubric.decide(90, 90, false, false)).isEqualTo(ReasoningStatus.READY);
        assertThat(ScoringRubric.decide(90, 90, true, false)).isEqualTo(ReasoningStatus.NEEDS_REVISION);
        assertThat(ScoringRubric.decide(74, 90, false, false)).isEqualTo(ReasoningStatus.NEEDS_REVISION);
        assertThat(ScoringRubric.decide(90, 49, false, false)).isEqualTo(ReasoningStatus.UNCERTAIN);
        assertThat(ScoringRubric.decide(40, 90, true, true)).isEqualTo(ReasoningStatus.UNCERTAIN);
    }
}
