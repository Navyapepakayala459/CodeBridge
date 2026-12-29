package com.codebridge.learning;

import com.codebridge.common.BaseEntity;
import com.codebridge.evaluation.MistakeCategory;
import com.codebridge.problems.ContentSource;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "hints")
public class Hint extends BaseEntity {
    private Long sessionId;
    private Long submissionId;
    private int level;
    @Enumerated(EnumType.STRING)
    private MistakeCategory category;
    private String content;
    private String levelReason;
    @Enumerated(EnumType.STRING)
    private ContentSource source;
}
