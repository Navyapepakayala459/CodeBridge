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
@Table(name = "counterexamples")
public class Counterexample extends BaseEntity {
    private Long evaluationId;
    @Enumerated(EnumType.STRING)
    private MistakeCategory category;
    private String input;
    private String expectedOutput;
    /** What the AI thinks the pseudocode would print. Nothing was executed to get this value. */
    private String predictedOutput;
    private String pseudocodeStep;
    private String explanation;
    private String guidance;
    @Enumerated(EnumType.STRING)
    private Verification verification;
    private String verificationNote;
}
