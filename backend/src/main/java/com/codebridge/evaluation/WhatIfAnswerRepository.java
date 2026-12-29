package com.codebridge.evaluation;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WhatIfAnswerRepository extends JpaRepository<WhatIfAnswer, Long> {
    List<WhatIfAnswer> findBySessionIdOrderById(Long sessionId);
}
