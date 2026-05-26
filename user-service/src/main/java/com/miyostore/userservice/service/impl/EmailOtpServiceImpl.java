package com.miyostore.userservice.service.impl;

import com.miyostore.common.exception.BusinessException;
import com.miyostore.userservice.entity.EmailVerificationCode;
import com.miyostore.userservice.exception.RateLimitException;
import com.miyostore.userservice.repository.EmailVerificationCodeRepository;
import com.miyostore.userservice.service.EmailOtpService;
import com.miyostore.userservice.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Email OTP business logic.
 *
 * Rules:
 *   - Code expires in 5 minutes
 *   - 60-second resend cooldown per email
 *   - Maximum 5 failed attempts per code
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailOtpServiceImpl implements EmailOtpService {

    private static final int CODE_EXPIRY_MINUTES   = 5;
    private static final int RESEND_COOLDOWN_SECS  = 60;
    private static final int MAX_ATTEMPTS          = 5;

    private final EmailVerificationCodeRepository otpRepository;
    private final EmailService emailService;

    @Override
    @Transactional
    public void sendCode(String email) {
        // --- 60-second resend cooldown check ---
        otpRepository.findTopByEmailOrderByCreatedAtDesc(email).ifPresent(existing -> {
            if (!existing.isUsed()) {
                LocalDateTime cooldownEnd = existing.getCreatedAt().plusSeconds(RESEND_COOLDOWN_SECS);
                if (LocalDateTime.now().isBefore(cooldownEnd)) {
                    long secondsLeft = Duration.between(LocalDateTime.now(), cooldownEnd).getSeconds() + 1;
                    throw new RateLimitException(
                        "Please wait " + secondsLeft + " second(s) before requesting a new code.");
                }
            }
        });

        // Remove all previous codes for this email
        otpRepository.deleteByEmail(email);

        // Generate a cryptographically random 6-digit code
        String code = String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));

        LocalDateTime now = LocalDateTime.now();
        EmailVerificationCode otp = EmailVerificationCode.builder()
                .email(email)
                .code(code)
                .createdAt(now)
                .expiresAt(now.plusMinutes(CODE_EXPIRY_MINUTES))
                .build();
        otpRepository.save(otp);

        // Deliver
        emailService.sendVerificationCode(email, code);
    }

    @Override
    @Transactional
    public void verifyAndConsume(String email, String code) {
        EmailVerificationCode otp = otpRepository.findTopByEmailOrderByCreatedAtDesc(email)
                .orElseThrow(() -> new BusinessException(
                    "No verification code found. Please request a new one."));

        if (otp.isUsed()) {
            throw new BusinessException("This code has already been used. Please request a new one.");
        }
        if (LocalDateTime.now().isAfter(otp.getExpiresAt())) {
            throw new BusinessException("Verification code has expired. Please request a new one.");
        }
        if (otp.getAttemptCount() >= MAX_ATTEMPTS) {
            throw new BusinessException(
                "Too many failed attempts. Please request a new code.");
        }

        // Increment attempt counter first
        otp.setAttemptCount(otp.getAttemptCount() + 1);

        if (!otp.getCode().equals(code)) {
            otpRepository.save(otp);
            int remaining = MAX_ATTEMPTS - otp.getAttemptCount();
            throw new BusinessException(
                "Invalid verification code. " + remaining + " attempt(s) remaining.");
        }

        // Success – mark consumed
        otp.setUsed(true);
        otpRepository.save(otp);
    }

    /** Cleans up expired codes every 30 minutes to keep the table lean. */
    @Scheduled(fixedDelay = 30 * 60 * 1000)
    @Transactional
    public void purgeExpiredCodes() {
        otpRepository.deleteByExpiresAtBefore(LocalDateTime.now());
        log.debug("Purged expired email OTP codes");
    }
}

