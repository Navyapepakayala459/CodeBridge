package com.codebridge.execution;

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
@Table(name = "code_submissions")
public class CodeSubmission extends BaseEntity {
    public enum Kind { RUN, SUBMIT }

    private Long sessionId;
    @Enumerated(EnumType.STRING)
    private Kind kind;
    @Enumerated(EnumType.STRING)
    private Language language;
    private String source;
    @Enumerated(EnumType.STRING)
    private Verdict verdict;
    private int passed;
    private int total;
    private String compileOutput = "";
}
