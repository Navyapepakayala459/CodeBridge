package com.codebridge.evaluation;

import com.codebridge.common.BaseEntity;
import com.codebridge.common.StringListConverter;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "reasoning_evaluations")
public class ReasoningEvaluation extends BaseEntity {
    private Long submissionId;
    @Enumerated(EnumType.STRING)
    private ReasoningStatus status;
    private int score;
    private int logicScore;
    private int completenessScore;
    private int edgeCaseScore;
    private int dataStructureScore;
    private int terminationScore;
    private int confidence;
    @Convert(converter = StringListConverter.class)
    private List<String> strengths = List.of();
    @Convert(converter = StringListConverter.class)
    private List<String> missingRequirements = List.of();
    @Convert(converter = StringListConverter.class)
    private List<String> improvements = List.of();
    private String nextAction;
    private String limitations;
}
