package com.codebridge.evaluation;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ReasoningEvaluationRepository extends JpaRepository<ReasoningEvaluation, Long> {
    @Query("""
            select e from ReasoningEvaluation e, PseudocodeSubmission p
            where e.submissionId = p.id and p.sessionId = :sessionId order by p.attemptNo""")
    List<ReasoningEvaluation> ofSession(Long sessionId);

    default Optional<ReasoningEvaluation> latest(Long sessionId) {
        var all = ofSession(sessionId);
        return all.isEmpty() ? Optional.empty() : Optional.of(all.getLast());
    }

    interface SessionScore {
        Long getSessionId();
        int getScore();
    }

    /** The best reasoning score of every session of one student. */
    @Query("""
            select p.sessionId as sessionId, max(e.score) as score
            from ReasoningEvaluation e, PseudocodeSubmission p, LearningSession s
            where e.submissionId = p.id and p.sessionId = s.id and s.userId = :userId group by p.sessionId""")
    List<SessionScore> bestScores(Long userId);
}
