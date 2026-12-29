package com.codebridge.learning;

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
@Table(name = "session_events")
public class SessionEvent extends BaseEntity {
    public enum Type {
        STARTED, ANALYZED, CLARIFICATION_NEEDED, PSEUDOCODE_SUBMITTED, REASONING_EVALUATED, EVALUATION_FAILED, HINT_GIVEN,
        EXPLORATORY_STARTED, CODE_SUBMITTED, TESTS_FAILED, EXECUTION_FAILED, SOLVED, FINAL_REVIEWED, SOLUTION_REVEALED,
        APPROACH_ACKNOWLEDGED, SOLUTION_EXPLAINED, WHAT_IF_ANSWERED, RESTARTED, RECOVERED
    }

    private Long sessionId;
    @Enumerated(EnumType.STRING)
    private Type type;
    @Enumerated(EnumType.STRING)
    private SessionState fromState;
    @Enumerated(EnumType.STRING)
    private SessionState toState;
    private String detail = "";
}
