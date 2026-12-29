package com.codebridge.auth;

import com.codebridge.common.ApiException;
import com.codebridge.security.CurrentUser;
import com.codebridge.security.RateLimiter;
import com.codebridge.users.Role;
import com.codebridge.users.UserDtos.ProfileResponse;
import com.codebridge.users.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Authentication")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UserService users;
    private final AuthenticationManager authentication;
    private final SecurityContextRepository contexts;
    private final RateLimiter rateLimiter;

    public record RegisterRequest(@NotBlank @Size(max = 80) String displayName,
                                  @NotBlank @Email @Size(max = 254) String email,
                                  @NotBlank @Size(min = 8, max = 72, message = "Use 8 to 72 characters") String password) {}

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    /** user is null for a visitor who is not logged in. */
    public record SessionResponse(ProfileResponse user) {}

    @Operation(summary = "Create a student account and log in")
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    ProfileResponse register(@Valid @RequestBody RegisterRequest body, HttpServletRequest request, HttpServletResponse response) {
        rateLimiter.checkRegistration(request.getRemoteAddr());
        users.create(body.email(), body.password(), body.displayName(), Role.STUDENT);
        return login(body.email(), body.password(), request, response);
    }

    @Operation(summary = "Log in")
    @PostMapping("/login")
    ProfileResponse login(@Valid @RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        rateLimiter.checkLogin(request.getRemoteAddr(), UserService.normalizeEmail(body.email()));
        return login(body.email(), body.password(), request, response);
    }

    @Operation(summary = "Who is logged in? Also sets the CSRF cookie")
    @GetMapping("/session")
    SessionResponse session(@AuthenticationPrincipal CurrentUser user) {
        return new SessionResponse(user == null ? null : users.view(user.id()));
    }

    private ProfileResponse login(String email, String password, HttpServletRequest request, HttpServletResponse response) {
        CurrentUser user;
        try {
            var result = authentication.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, password));
            user = ((CurrentUser) result.getPrincipal()).withoutPassword();
        } catch (AuthenticationException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS", "The email or password is not correct.");
        }
        // A new session id after login prevents session fixation.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        return users.view(user.id());
    }
}
