package com.codebridge.users;

import com.codebridge.common.BaseEntity;
import com.codebridge.common.StringListConverter;
import com.codebridge.execution.Language;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "user_profiles")
public class UserProfile extends BaseEntity {
    private Long userId;
    private String displayName;
    @Enumerated(EnumType.STRING)
    private SkillLevel skillLevel = SkillLevel.BEGINNER;
    @Enumerated(EnumType.STRING)
    private Language preferredLanguage = Language.PYTHON;
    private String learningGoal = "";
    @Convert(converter = StringListConverter.class)
    private List<String> preferredTopics = List.of();
}
