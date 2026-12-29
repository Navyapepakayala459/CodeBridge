package com.codebridge.llm;

import com.codebridge.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "ai_usage_logs")
public class AiUsageLog extends BaseEntity {
    public enum Status { SUCCESS, ERROR, CACHED }

    private Long userId;
    private String operation;
    private String provider;
    private String model;
    @Enumerated(EnumType.STRING)
    private Status status;
    private Long inputTokens;
    private Long outputTokens;
    private BigDecimal estimatedCost;
    private int latencyMs;
    private String error;
}
