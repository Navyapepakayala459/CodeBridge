package com.codebridge.problems;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProblemAnalysisRepository extends JpaRepository<ProblemAnalysis, Long> {
    Optional<ProblemAnalysis> findByProblemId(Long problemId);
}
