package com.codebridge.users;

import com.codebridge.security.CurrentUser;
import com.codebridge.users.UserDtos.PasswordRequest;
import com.codebridge.users.UserDtos.ProfileRequest;
import com.codebridge.users.UserDtos.ProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Profile")
@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {
    private final UserService users;

    @Operation(summary = "Read your own profile")
    @GetMapping
    ProfileResponse get(@AuthenticationPrincipal CurrentUser user) {
        return users.view(user.id());
    }

    @Operation(summary = "Change your profile and learning preferences")
    @PutMapping
    ProfileResponse update(@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody ProfileRequest request) {
        return users.update(user.id(), request);
    }

    @Operation(summary = "Change your password")
    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void password(@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody PasswordRequest request) {
        users.changePassword(user.id(), request);
    }
}
