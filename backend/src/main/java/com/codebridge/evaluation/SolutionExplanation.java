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
@Table(name = "solution_explanations")
public class SolutionExplanation extends BaseEntity {
    private Long sessionId;
    private String whyItWorks;
    private String dataStructure;
    private String edgeCases;
    private String complexity;
    @Enumerated(EnumType.STRING)
    private Understanding understanding;
    private String feedback;
    @Convert(converter = StringListConverter.class)
    private List<String> gaps = List.of();
}
