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

import java.util.HashSet;
import java.util.Set;

/**
 * Reads the {@code ADMIN_EMAILS} environment variable at startup and ensures
 * each listed address has an active account with {@code ROLE_ADMIN}.
 *
 * Comma-separated format: {@code admin@miyostore.com,ops@miyostore.com}
 *
 * Behaviour:
 *   – Email already exists as admin  → no-op
 *   – Email exists without ROLE_ADMIN → promotes to admin
 *   – Email does not exist            → creates a new admin account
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
                    boolean changed = false;
                    if (!user.getRoles().contains(User.Role.ROLE_ADMIN)) {
                        user.getRoles().add(User.Role.ROLE_ADMIN);
                        changed = true;
                    }
                    // Admin accounts should only hold ROLE_ADMIN, not ROLE_USER
                    if (user.getRoles().remove(User.Role.ROLE_USER)) {
                        changed = true;
                    }
                    if (changed) {
                        userRepository.save(user);
                        log.info("Updated admin roles for: {}", email);
                    } else {
                        log.debug("Admin already configured, skipping: {}", email);
                    }
                },
                () -> {
                    // New admin accounts get only ROLE_ADMIN
                    Set<User.Role> roles = new HashSet<>(Set.of(User.Role.ROLE_ADMIN));
                    User admin = User.builder()
                            .email(email)
                            .username(email.split("@")[0])
                            .authProvider(User.AuthProvider.LOCAL)
                            .roles(roles)
                            .build();
                    userRepository.save(admin);
                    log.info("Created initial admin account: {}", email);
                }
            );
        }
    }
}

