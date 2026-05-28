package com.miyostore.userservice.controller;

import com.miyostore.common.response.ApiResponse;
import com.miyostore.userservice.dto.*;
import com.miyostore.userservice.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * Passwordless authentication endpoints.
 *
 * ── Regular-user ──────────────────────────────────────────────────────────────
 *   POST /api/auth/email/send-code    – Send 6-digit OTP to email
 *   POST /api/auth/email/login        – Verify OTP, get access JWT (15 min) + refresh token (7 days)
 *   POST /api/auth/google/login       – Google ID token → access JWT (15 min) + refresh token (7 days)
 *   POST /api/auth/refresh            – Use refresh token to get new access token
 *   POST /api/auth/logout             – Logout (client-side token removal)
 *
 * ── Admin ─────────────────────────────────────────────────────────────────────
 *   POST /api/auth/admin/email/send-code  – Send OTP (silently no-op for non-admins)
 *   POST /api/auth/admin/email/login      – Verify OTP, get JWT (15 min)
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // ── Regular-user endpoints ────────────────────────────────────────────────

    @PostMapping("/email/send-code")
    public ApiResponse<Void> sendEmailCode(@Valid @RequestBody EmailSendCodeRequest request) {
        authService.sendEmailCode(request.getEmail());
        return ApiResponse.ok("Verification code sent. Check your inbox.", null);
    }

    @PostMapping("/email/login")
    public ApiResponse<AuthResponse> emailLogin(@Valid @RequestBody EmailVerifyRequest request) {
        AuthResponse response = authService.loginWithEmailCode(request.getEmail(), request.getCode());
        return ApiResponse.ok("Login successful", response);
    }

    @PostMapping("/google/login")
    public ApiResponse<AuthResponse> googleLogin(@Valid @RequestBody GoogleLoginRequest request) {
        AuthResponse response = authService.loginWithGoogle(request.getIdToken());
        return ApiResponse.ok("Login successful", response);
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        // In a stateless JWT system, logout is handled client-side by removing the token.
        // This endpoint provides a standardized way to acknowledge the logout request.
        return ApiResponse.ok("Logout successful. Please remove the token from your client.", null);
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refreshAccessToken(request.getRefreshToken());
        return ApiResponse.ok("Token refreshed successfully", response);
    }

    // ── Admin endpoints ───────────────────────────────────────────────────────

    @PostMapping("/admin/email/send-code")
    public ApiResponse<Void> sendAdminEmailCode(@Valid @RequestBody EmailSendCodeRequest request) {
        authService.sendAdminEmailCode(request.getEmail());
        // Always return the same message regardless of whether the email is an admin (anti-enumeration)
        return ApiResponse.ok("If the email is registered as an administrator, a code has been sent.", null);
    }

    @PostMapping("/admin/email/login")
    public ApiResponse<AuthResponse> adminEmailLogin(@Valid @RequestBody EmailVerifyRequest request) {
        AuthResponse response = authService.adminLoginWithEmailCode(request.getEmail(), request.getCode());
        return ApiResponse.ok("Admin login successful", response);
    }
}

