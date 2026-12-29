package com.codebridge.execution;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CodeSubmissionRepository extends JpaRepository<CodeSubmission, Long> {
    List<CodeSubmission> findBySessionIdAndKindOrderByIdAsc(Long sessionId, CodeSubmission.Kind kind);

    Optional<CodeSubmission> findFirstBySessionIdOrderByIdDesc(Long sessionId);

    @Query("select c from CodeSubmission c, LearningSession s where c.sessionId = s.id and s.userId = :userId and c.kind = 'SUBMIT' order by c.id")
    List<CodeSubmission> submissionsOf(Long userId);
}
