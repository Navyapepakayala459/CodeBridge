package com.codebridge.learning;

import com.codebridge.common.BaseEntity;
import com.codebridge.execution.Language;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "code_drafts")
public class CodeDraft extends BaseEntity {
    private Long sessionId;
    @Enumerated(EnumType.STRING)
    private Language language;
    private String source;
}
