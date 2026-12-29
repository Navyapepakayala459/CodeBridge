package com.codebridge.configuration;

import com.codebridge.users.Role;
import com.codebridge.users.UserRepository;
import com.codebridge.users.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Creates the optional administrator from ADMIN_EMAIL and ADMIN_PASSWORD on the first start. */
@Component
@RequiredArgsConstructor
public class AdminAccountInitializer implements ApplicationRunner {
    private final CodeBridgeProperties properties;
    private final UserRepository users;
    private final UserService userService;

    @Override
    public void run(ApplicationArguments args) {
        var admin = properties.admin();
        if (admin.email() == null || admin.email().isBlank() || admin.password() == null || admin.password().isBlank()) {
            return;
        }
        if (users.findByEmail(UserService.normalizeEmail(admin.email())).isEmpty()) {
            userService.create(admin.email(), admin.password(), "Administrator", Role.ADMIN);
        }
    }
}
