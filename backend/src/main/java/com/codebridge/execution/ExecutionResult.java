package com.codebridge.execution;

import com.codebridge.common.BaseEntity;
import com.codebridge.problems.TestKind;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "execution_results")
public class ExecutionResult extends BaseEntity {
    private Long submissionId;
    private int position;
    @Enumerated(EnumType.STRING)
    private TestKind kind;
    @Enumerated(EnumType.STRING)
    private Verdict verdict;
    private String input;
    private String expectedOutput;
    private String actualOutput;
    private String errorOutput;
    private Integer timeMs;
    private Integer memoryKb;
}
