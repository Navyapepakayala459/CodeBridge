package com.codebridge.llm;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiCacheRepository extends JpaRepository<AiCacheEntry, Long> {
    Optional<AiCacheEntry> findByCacheKey(String cacheKey);
}
