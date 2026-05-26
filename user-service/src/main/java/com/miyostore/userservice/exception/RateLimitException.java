package com.miyostore.userservice.exception;

/**
 * Thrown when a rate-limit (e.g. OTP resend cooldown) is exceeded.
 * Maps to HTTP 429 in {@link com.miyostore.userservice.config.GlobalExceptionHandler}.
 */
public class RateLimitException extends RuntimeException {

    public RateLimitException(String message) {
        super(message);
    }
}

