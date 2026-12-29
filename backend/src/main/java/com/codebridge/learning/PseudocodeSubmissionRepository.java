package com.codebridge.learning;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PseudocodeSubmissionRepository extends JpaRepository<PseudocodeSubmission, Long> {
    List<PseudocodeSubmission> findBySessionIdOrderByAttemptNo(Long sessionId);
}
