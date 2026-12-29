package com.codebridge.learning;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface HintRepository extends JpaRepository<Hint, Long> {
    List<Hint> findBySessionIdOrderById(Long sessionId);

    @Query("select h from Hint h, LearningSession s where h.sessionId = s.id and s.userId = :userId")
    List<Hint> ofUser(Long userId);
}
