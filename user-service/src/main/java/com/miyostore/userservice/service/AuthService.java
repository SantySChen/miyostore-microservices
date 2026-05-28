package com.miyostore.userservice.service;

import com.miyostore.userservice.dto.AuthResponse;

/**
 * Passwordless authentication operations.
 * A single login flow handles both regular users and admins.
 * The response contains {@code roles} and {@code redirectUrl} so the
 * frontend knows which page to navigate to after a successful login.
 */
public interface AuthService {

    /**
     * Sends a 6-digit OTP to {@code email}.
     * Works for all roles (user and admin). First-time emails get an account on first OTP login.
     */
    void sendEmailCode(String email);

    /**
     * Verifies the OTP and returns a JWT + refresh token.
     * Token expiry: admin → longer-lived; regular user → standard.
     * Response includes {@code redirectUrl}: "/admin" for admins, "/" otherwise.
     */
    AuthResponse loginWithEmailCode(String email, String code);

    /**
     * Validates a Google ID token, binds/creates account by email.
     * Response includes {@code redirectUrl} based on role.
     */
    AuthResponse loginWithGoogle(String idToken);

    /** Uses a valid refresh token to get a new access token without re-authenticating. */
    AuthResponse refreshAccessToken(String refreshToken);
}
