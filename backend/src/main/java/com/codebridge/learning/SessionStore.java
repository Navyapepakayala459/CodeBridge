package com.codebridge.learning;

import com.codebridge.common.ApiException;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Loads sessions with an ownership check and performs every state change. */
@Service
@RequiredArgsConstructor
public class SessionStore {
    /** Longer than any AI or Judge0 step can take, so a busy session this old was interrupted. */
    private static final Duration STUCK_AFTER = Duration.ofMinutes(10);

    private final LearningSessionRepository sessions;
    private final SessionEventRepository events;

    @Transactional
    public LearningSession owned(Long userId, Long sessionId) {
        var session = sessions.findByIdAndUserId(sessionId, userId).orElseThrow(() -> ApiException.notFound("The learning session"));
        if (session.getState().isBusy() && session.getUpdatedAt().isBefore(Instant.now().minus(STUCK_AFTER))) {
            var back = session.getState() == SessionState.REASONING_EVALUATION ? SessionState.REASONING_REQUIRED
                    : session.getState() == SessionState.FINAL_EVALUATION ? SessionState.COMPLETED : codingState(session);
            move(session, back, SessionEvent.Type.RECOVERED, "The previous step was interrupted");
        }
        return session;
    }

    /** Where the student returns to when a code run did not lead to a new solution. */
    public static SessionState codingState(LearningSession session) {
        return session.getSolvedAt() == null ? SessionState.IMPLEMENTATION_READY : SessionState.COMPLETED;
    }

    /** Call this inside a transaction with a session that was loaded in the same transaction. */
    public void move(LearningSession session, SessionState to, SessionEvent.Type type, String detail) {
        var from = session.getState();
        LearningStateMachine.check(from, to);
        session.setState(to);
        sessions.saveAndFlush(session);
        log(session, from, type, detail);
    }

    public void note(LearningSession session, SessionEvent.Type type, String detail) {
        log(session, session.getState(), type, detail);
    }

    private void log(LearningSession session, SessionState from, SessionEvent.Type type, String detail) {
        var event = new SessionEvent();
        event.setSessionId(session.getId());
        event.setType(type);
        event.setFromState(from);
        event.setToState(session.getState());
        event.setDetail(detail.length() > 500 ? detail.substring(0, 500) : detail);
        events.save(event);
    }
}
