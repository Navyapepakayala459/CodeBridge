package com.codebridge.llm;

import com.codebridge.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "ai_response_cache")
public class AiCacheEntry extends BaseEntity {
    private String cacheKey;
    private String response;
}
