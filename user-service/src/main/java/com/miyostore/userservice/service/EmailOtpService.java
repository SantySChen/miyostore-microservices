package com.miyostore.userservice.service;

/**
 * Manages Email OTP code generation, delivery and verification.
 */
public interface EmailOtpService {

    /**
     * Generates a 6-digit code, persists it, and sends it to the given email.
     * Enforces a 60-second resend cooldown (throws {@link com.miyostore.userservice.exception.RateLimitException}).
     */
    void sendCode(String email);

    /**
     * Verifies {@code code} for {@code email}.
     * Increments attempt counter on every call.
     * Marks the code as used on success.
     * Throws {@link com.miyostore.common.exception.BusinessException} on any failure.
     */
    void verifyAndConsume(String email, String code);
}

