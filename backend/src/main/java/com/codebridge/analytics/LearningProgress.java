package com.codebridge.analytics;

import com.codebridge.common.BaseEntity;
import com.codebridge.problems.Topic;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "learning_progress")
public class LearningProgress extends BaseEntity {
    private Long userId;
    @Enumerated(EnumType.STRING)
    private Topic topic;
    private int attempted;
    private int solved;
    private Integer averageReasoning;
    private int hintsUsed;
    private int mastery;
}
