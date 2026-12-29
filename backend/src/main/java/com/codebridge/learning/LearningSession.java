package com.codebridge.learning;

import com.codebridge.common.BaseEntity;
import com.codebridge.execution.Language;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

/** The memory of the agent for one student and one problem. */
@Getter
@Setter
@Entity
@DynamicUpdate // autosaved drafts are written separately and must not be overwritten
@Table(name = "learning_sessions")
public class LearningSession extends BaseEntity {
    private Long userId;
    private Long problemId;
    @Enumerated(EnumType.STRING)
    private SessionState state = SessionState.PROBLEM_ANALYSIS;
    @Enumerated(EnumType.STRING)
    private Language language;
    private String pseudocodeDraft = "";
    /** True when the student started coding before the reasoning was confirmed. */
    private boolean exploratory;
    /** True when the last AI step of this session failed. */
    private boolean aiUnavailable;
    private int failedReasoning;
    private int failedSubmissions;
    private Instant solvedAt;
    private Instant solutionRevealedAt;
    @Version
    private long version;
}
