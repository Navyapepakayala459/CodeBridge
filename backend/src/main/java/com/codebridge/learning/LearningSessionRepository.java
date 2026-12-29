package com.codebridge.learning;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface LearningSessionRepository extends JpaRepository<LearningSession, Long> {
    Optional<LearningSession> findByIdAndUserId(Long id, Long userId);

    Optional<LearningSession> findByUserIdAndProblemId(Long userId, Long problemId);

    List<LearningSession> findByUserIdAndProblemIdIn(Long userId, Collection<Long> problemIds);

    List<LearningSession> findByUserIdOrderByUpdatedAtDesc(Long userId);

    boolean existsByProblemId(Long problemId);

    @Modifying
    @Query("update LearningSession s set s.pseudocodeDraft = :text where s.id = :id")
    void saveDraft(Long id, String text);
}
