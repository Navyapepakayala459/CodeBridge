package com.codebridge.analytics;

import com.codebridge.common.BaseEntity;
import com.codebridge.evaluation.MistakeCategory;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "mistake_history")
public class MistakeHistory extends BaseEntity {
    private Long userId;
    @Enumerated(EnumType.STRING)
    private MistakeCategory category;
    private int occurrences;
    private int corrected;
    private Long lastProblemId;
    private Instant lastSeenAt;
}
