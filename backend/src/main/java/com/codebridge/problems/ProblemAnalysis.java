package com.codebridge.problems;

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
@Table(name = "problem_analyses")
public class ProblemAnalysis extends BaseEntity {
    private Long problemId;
    @Enumerated(EnumType.STRING)
    private ContentSource source;
    private String objective;
    @Convert(converter = StringListConverter.class)
    private List<String> inputAttributes = List.of();
    @Convert(converter = StringListConverter.class)
    private List<String> outputRequirements = List.of();
    @Convert(converter = StringListConverter.class)
    private List<String> constraintsFound = List.of();
    @Convert(converter = StringListConverter.class)
    private List<String> concepts = List.of();
    @Convert(converter = StringListConverter.class)
    private List<String> edgeCases = List.of();
    @Convert(converter = StringListConverter.class)
    private List<String> dataStructures = List.of();
    private String expectedComplexity = "";
    private boolean needsClarification;
    @Convert(converter = StringListConverter.class)
    private List<String> clarifyingQuestions = List.of();
}
