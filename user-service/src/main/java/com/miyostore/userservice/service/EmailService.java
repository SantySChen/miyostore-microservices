package com.miyostore.userservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Sends transactional emails.
 *
 * When {@code app.email.mock=true} (local profile) the code is only logged,
 * so no real SMTP credentials are required during development.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.email.from:noreply@miyostore.com}")
    private String fromAddress;

    @Value("${app.email.mock:false}")
    private boolean mockMode;

    /**
     * Sends a 6-digit verification code to {@code to}.
     */
    public void sendVerificationCode(String to, String code) {
        if (mockMode) {
            log.info("[MOCK EMAIL] Verification code for {}: {}", to, code);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(to);
        message.setSubject("MiyoStore – Your verification code");
        message.setText(
            "Hi,\n\n" +
            "Your MiyoStore verification code is:\n\n" +
            "  " + code + "\n\n" +
            "This code is valid for 5 minutes. Do not share it with anyone.\n\n" +
            "If you did not request this code, you can safely ignore this email.\n\n" +
            "– The MiyoStore Team"
        );

        mailSender.send(message);
        log.debug("Verification code sent to {}", to);
    }
}

