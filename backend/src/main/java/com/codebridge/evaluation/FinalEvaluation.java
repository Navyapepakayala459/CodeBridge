package com.codebridge.evaluation;

import com.codebridge.common.BaseEntity;
import com.codebridge.common.StringListConverter;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "final_evaluations")
public class FinalEvaluation extends BaseEntity {
    private Long sessionId;
    private Long submissionId;
    private int passPercentage;
    private Integer reasoningScore;
    /** False when only the measured test results exist because the AI review was not possible. */
    private boolean aiReviewed;
    private Integer implementationScore;
    private Integer readabilityScore;
    private Integer qualityScore;
    private Integer consistencyScore;
    private String consistencyNote = "";
    private boolean approachDiffers;
    private boolean approachAcknowledged;
    private String estimatedTime = "";
    private String estimatedSpace = "";
    private String complexityNote = "";
    @Convert(converter = StringListConverter.class)
    private List<String> potentialIssues = List.of();
    @Convert(converter = StringListConverter.class)
    private List<String> suggestions = List.of();
    private String summary = "";
}
