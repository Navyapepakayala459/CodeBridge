package com.codebridge.problems;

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
@Table(name = "problem_test_cases")
public class ProblemTestCase extends BaseEntity {
    private Long problemId;
    private int position;
    @Enumerated(EnumType.STRING)
    private TestKind kind;
    private String input;
    private String expectedOutput;
}
