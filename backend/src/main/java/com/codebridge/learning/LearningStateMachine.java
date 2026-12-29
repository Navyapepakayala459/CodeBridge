package com.codebridge.learning;

import static com.codebridge.learning.SessionState.*;

import com.codebridge.common.ApiException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/** The only allowed moves between learning states. */
public final class LearningStateMachine {
    private static final Map<SessionState, Set<SessionState>> MOVES = new EnumMap<>(Map.of(
            PROBLEM_ANALYSIS, Set.of(REASONING_REQUIRED, IMPLEMENTATION_READY),
            REASONING_REQUIRED, Set.of(REASONING_EVALUATION, IMPLEMENTATION_READY),
            REASONING_EVALUATION, Set.of(REASONING_REQUIRED, REVISION_REQUIRED, HINT_AVAILABLE, IMPLEMENTATION_READY),
            REVISION_REQUIRED, Set.of(REASONING_EVALUATION, HINT_AVAILABLE, IMPLEMENTATION_READY),
            HINT_AVAILABLE, Set.of(REASONING_EVALUATION, IMPLEMENTATION_READY),
            IMPLEMENTATION_READY, Set.of(CODE_EXECUTION, REASONING_EVALUATION),
            CODE_EXECUTION, Set.of(IMPLEMENTATION_READY, FINAL_EVALUATION, COMPLETED),
            FINAL_EVALUATION, Set.of(COMPLETED),
            COMPLETED, Set.of(CODE_EXECUTION, REASONING_REQUIRED)));

    private LearningStateMachine() {}

    public static boolean canMove(SessionState from, SessionState to) {
        return MOVES.get(from).contains(to);
    }

    public static void check(SessionState from, SessionState to) {
        if (!canMove(from, to)) {
            throw ApiException.conflict("WRONG_STAGE", from.isBusy()
                    ? "The previous step is still running. Please wait a moment."
                    : "This step is not available at the current learning stage.");
        }
    }
}
