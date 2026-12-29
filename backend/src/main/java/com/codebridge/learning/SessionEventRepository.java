package com.codebridge.learning;

import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SessionEventRepository extends JpaRepository<SessionEvent, Long> {
    List<SessionEvent> findBySessionIdOrderById(Long sessionId);

    interface Activity {
        Long getSessionId();
        String getProblemTitle();
        SessionEvent.Type getType();
        String getDetail();
        java.time.Instant getCreatedAt();
    }

    @Query("""
            select e.sessionId as sessionId, p.title as problemTitle, e.type as type, e.detail as detail, e.createdAt as createdAt
            from SessionEvent e, LearningSession s, Problem p
            where e.sessionId = s.id and s.problemId = p.id and s.userId = :userId order by e.id desc""")
    List<Activity> activityOf(Long userId, Limit limit);
}
