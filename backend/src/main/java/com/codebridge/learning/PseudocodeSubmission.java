package com.codebridge.learning;

import com.codebridge.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "pseudocode_submissions")
public class PseudocodeSubmission extends BaseEntity {
    private Long sessionId;
    private int attemptNo;
    private String content;
}
