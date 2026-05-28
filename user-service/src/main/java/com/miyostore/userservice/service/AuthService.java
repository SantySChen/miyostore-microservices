package com.miyostore.userservice.service;

import com.miyostore.userservice.dto.AuthResponse;

/**
 * Passwordless authentication operations.
 */
public interface AuthService {

    // ── Regular-user endpoints ──────────────────────────────────────────────

    /** Sends a 6-digit OTP to {@code email}. First-time emails get an account on first login. */
    void sendEmailCode(String email);

    /** Verifies the OTP, auto-creates account if new, returns a 15-minute access JWT + 7-day refresh token. */
    AuthResponse loginWithEmailCode(String email, String code);

    /** Validates a Google ID token, binds/creates account by email, returns a 15-minute access JWT + 7-day refresh token. */
    AuthResponse loginWithGoogle(String idToken);

    /** Uses a valid refresh token to get a new access token without re-authenticating. */
    AuthResponse refreshAccessToken(String refreshToken);

    // ── Admin endpoints ─────────────────────────────────────────────────────

    /**
     * Sends OTP only if {@code email} belongs to an ROLE_ADMIN user.
     * Always returns normally for non-admin emails (anti-enumeration).
     */
    void sendAdminEmailCode(String email);

    /** Verifies OTP for an admin account, returns a 15-minute JWT. */
    AuthResponse adminLoginWithEmailCode(String email, String code);
}

