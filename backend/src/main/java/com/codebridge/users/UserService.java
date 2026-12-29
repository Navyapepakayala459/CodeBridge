package com.codebridge.users;

import com.codebridge.common.ApiException;
import com.codebridge.users.UserDtos.PasswordRequest;
import com.codebridge.users.UserDtos.ProfileRequest;
import com.codebridge.users.UserDtos.ProfileResponse;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository users;
    private final UserProfileRepository profiles;
    private final PasswordEncoder passwords;

    public static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public User create(String email, String password, String displayName, Role role) {
        checkPasswordLength(password);
        String normalized = normalizeEmail(email);
        if (users.findByEmail(normalized).isPresent()) {
            throw ApiException.conflict("EMAIL_TAKEN", "An account with this email already exists.");
        }
        var user = new User();
        user.setEmail(normalized);
        user.setPasswordHash(passwords.encode(password));
        user.setRole(role);
        users.save(user);
        var profile = new UserProfile();
        profile.setUserId(user.getId());
        profile.setDisplayName(displayName.strip());
        profiles.save(profile);
        return user;
    }

    public UserProfile profile(Long userId) {
        return profiles.findByUserId(userId).orElseThrow(() -> ApiException.notFound("The profile"));
    }

    @Transactional(readOnly = true)
    public ProfileResponse view(Long userId) {
        var user = users.findById(userId).orElseThrow(() -> ApiException.notFound("The user"));
        var p = profile(userId);
        return new ProfileResponse(user.getId(), user.getEmail(), user.getRole(), p.getDisplayName(), p.getSkillLevel(),
                p.getPreferredLanguage(), p.getLearningGoal(), p.getPreferredTopics());
    }

    @Transactional
    public ProfileResponse update(Long userId, ProfileRequest request) {
        var p = profile(userId);
        p.setDisplayName(request.displayName().strip());
        p.setSkillLevel(request.skillLevel());
        p.setPreferredLanguage(request.preferredLanguage());
        p.setLearningGoal(request.learningGoal().strip());
        p.setPreferredTopics(request.preferredTopics().stream().distinct().map(Enum::name).toList());
        return view(userId);
    }

    @Transactional
    public void changePassword(Long userId, PasswordRequest request) {
        var user = users.findById(userId).orElseThrow(() -> ApiException.notFound("The user"));
        if (!passwords.matches(request.currentPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("WRONG_PASSWORD", "The current password is not correct.");
        }
        checkPasswordLength(request.newPassword());
        user.setPasswordHash(passwords.encode(request.newPassword()));
    }

    /** BCrypt can only use the first 72 bytes, and some characters need more than one byte. */
    private void checkPasswordLength(String password) {
        if (password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiException.badRequest("BAD_PASSWORD", "Use a password with 8 to 72 characters.");
        }
    }
}
