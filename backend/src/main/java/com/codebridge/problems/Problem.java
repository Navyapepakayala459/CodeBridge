package com.codebridge.problems;

import com.codebridge.common.BaseEntity;
import com.codebridge.common.StringListConverter;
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
@Table(name = "problems")
public class Problem extends BaseEntity {
    private String slug;
    /** Null for library problems, otherwise the student who typed in this problem. */
    private Long ownerId;
    private String title;
    @Enumerated(EnumType.STRING)
    private Topic topic;
    @Enumerated(EnumType.STRING)
    private Difficulty difficulty;
    private String description;
    private String inputFormat;
    private String outputFormat;
    private String constraintsText;
    private String explanation = "";
    private String expectedTime = "";
    private String expectedSpace = "";
    @Convert(converter = StringListConverter.class)
    private List<String> curatedHints = List.of();
    private String referenceSolution;
    private String inputValidator;
    private String clarifications = "";
    private boolean published = true;

    public boolean isLibrary() {
        return ownerId == null;
    }

    public boolean hasReference() {
        return referenceSolution != null && !referenceSolution.isBlank();
    }
}
