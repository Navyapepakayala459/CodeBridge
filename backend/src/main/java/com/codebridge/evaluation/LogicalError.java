package com.codebridge.evaluation;

import com.codebridge.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "logical_errors")
public class LogicalError extends BaseEntity {
    private Long evaluationId;
    @Enumerated(EnumType.STRING)
    private MistakeCategory category;
    @Enumerated(EnumType.STRING)
    private Severity severity;
    private String pseudocodeStep;
    private String description;
    private String guidance;
}
