package com.codebridge.evaluation;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SolutionExplanationRepository extends JpaRepository<SolutionExplanation, Long> {
    Optional<SolutionExplanation> findFirstBySessionIdOrderByIdDesc(Long sessionId);
}
