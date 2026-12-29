package com.codebridge.learning;

import static com.codebridge.learning.SessionState.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.codebridge.common.ApiException;
import org.junit.jupiter.api.Test;

class LearningStateMachineTest {
    @Test
    void followsTheLearningPath() {
        SessionState[] path = {PROBLEM_ANALYSIS, REASONING_REQUIRED, REASONING_EVALUATION, REVISION_REQUIRED, REASONING_EVALUATION,
            IMPLEMENTATION_READY, CODE_EXECUTION, FINAL_EVALUATION, COMPLETED};
        for (int i = 1; i < path.length; i++) {
            assertThat(LearningStateMachine.canMove(path[i - 1], path[i])).isTrue();
        }
    }

    @Test
    void codeCannotRunBeforeReasoning() {
        for (var state : new SessionState[] {PROBLEM_ANALYSIS, REASONING_REQUIRED, REASONING_EVALUATION, REVISION_REQUIRED, HINT_AVAILABLE}) {
            assertThatThrownBy(() -> LearningStateMachine.check(state, CODE_EXECUTION)).isInstanceOf(ApiException.class);
        }
    }

    @Test
    void everyStateHasAWayOut() {
        for (var from : values()) {
            assertThat(values()).anyMatch(to -> LearningStateMachine.canMove(from, to));
        }
    }
}
