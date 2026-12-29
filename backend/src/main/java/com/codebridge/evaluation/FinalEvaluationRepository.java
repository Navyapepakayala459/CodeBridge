package com.codebridge.evaluation;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface FinalEvaluationRepository extends JpaRepository<FinalEvaluation, Long> {
    Optional<FinalEvaluation> findFirstBySessionIdOrderByIdDesc(Long sessionId);

    @Query("select f from FinalEvaluation f, LearningSession s where f.sessionId = s.id and s.userId = :userId order by f.id")
    List<FinalEvaluation> ofUser(Long userId);
}
