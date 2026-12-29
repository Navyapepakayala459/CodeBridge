package com.codebridge.users;

import com.codebridge.execution.Language;
import com.codebridge.problems.Topic;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public final class UserDtos {
    private UserDtos() {}

    public record ProfileResponse(Long id, String email, Role role, String displayName, SkillLevel skillLevel,
                                  Language preferredLanguage, String learningGoal, List<String> preferredTopics) {}

    public record ProfileRequest(@NotBlank @Size(max = 80) String displayName, @NotNull SkillLevel skillLevel,
                                 @NotNull Language preferredLanguage, @NotNull @Size(max = 300) String learningGoal,
                                 @NotNull @Size(max = 13) List<@NotNull Topic> preferredTopics) {}

    public record PasswordRequest(@NotBlank String currentPassword,
                                  @NotBlank @Size(min = 8, max = 72, message = "Use 8 to 72 characters") String newPassword) {}
}
