package com.codebridge.evaluation;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CounterexampleRepository extends JpaRepository<Counterexample, Long> {
    List<Counterexample> findByEvaluationIdOrderById(Long evaluationId);
}
