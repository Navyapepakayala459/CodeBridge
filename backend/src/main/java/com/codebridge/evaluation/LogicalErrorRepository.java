package com.codebridge.evaluation;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LogicalErrorRepository extends JpaRepository<LogicalError, Long> {
    List<LogicalError> findByEvaluationIdOrderById(Long evaluationId);
}
