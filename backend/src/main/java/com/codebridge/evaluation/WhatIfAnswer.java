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
@Table(name = "what_if_answers")
public class WhatIfAnswer extends BaseEntity {
    private Long sessionId;
    private String question;
    private String answer;
    @Enumerated(EnumType.STRING)
    private Understanding understanding;
    private String feedback;
}
