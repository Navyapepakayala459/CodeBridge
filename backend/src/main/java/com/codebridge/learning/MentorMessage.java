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
@Table(name = "mentor_messages")
public class MentorMessage extends BaseEntity {
    public enum Author { STUDENT, MENTOR }

    private Long sessionId;
    @Enumerated(EnumType.STRING)
    private Author author;
    private String content;
}
