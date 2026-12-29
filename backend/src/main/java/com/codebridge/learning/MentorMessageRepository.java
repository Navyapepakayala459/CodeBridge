package com.codebridge.learning;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MentorMessageRepository extends JpaRepository<MentorMessage, Long> {
    List<MentorMessage> findBySessionIdOrderById(Long sessionId);
}
