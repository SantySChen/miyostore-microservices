package com.miyostore.userservice.config;

import com.miyostore.userservice.entity.User;
import com.miyostore.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Reads the {@code app.admin.emails} config at startup and ensures
 * each listed address has an active account with {@code ROLE_ADMIN}.
 *
 * Comma-separated format: {@code admin@miyostore.com,ops@miyostore.com}
 *
 * Behaviour:
 *   – Email already exists as ROLE_ADMIN  → no-op
 *   – Email exists with ROLE_USER          → promoted to ROLE_ADMIN
 *   – Email does not exist                 → creates new ROLE_ADMIN account
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    @Value("${app.admin.emails:}")
    private String adminEmails;

    private final UserRepository userRepository;

    @Override
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(adminEmails)) {
            return;
        }

        for (String rawEmail : adminEmails.split(",")) {
            String email = rawEmail.trim().toLowerCase();
            if (!StringUtils.hasText(email)) continue;

            userRepository.findByEmail(email).ifPresentOrElse(
                user -> {
                    if (user.getRole() != User.Role.ROLE_ADMIN) {
                        user.setRole(User.Role.ROLE_ADMIN);
                        userRepository.save(user);
                        log.info("Promoted existing user to admin: {}", email);
                    } else {
                        log.debug("Admin already configured, skipping: {}", email);
                    }
                },
                () -> {
                    User admin = User.builder()
                            .email(email)
                            .username(email.split("@")[0])
                            .authProvider(User.AuthProvider.LOCAL)
                            .role(User.Role.ROLE_ADMIN)
                            .build();
                    userRepository.save(admin);
                    log.info("Created initial admin account: {}", email);
                }
            );
        }
    }
}
