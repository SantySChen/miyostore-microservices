package com.miyostore.userservice.controller;

import com.miyostore.common.response.ApiResponse;
import com.miyostore.userservice.dto.*;
import com.miyostore.userservice.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * Unified authentication endpoints (all roles use the same login flow).
 *
 *   POST /api/auth/email/send-code   – Send 6-digit OTP (works for both user & admin)
 *   POST /api/auth/email/login       – Verify OTP → JWT + refresh token
 *                                      Response includes:
 *                                        • roles        – ["ROLE_USER"] or ["ROLE_ADMIN", ...]
 *                                        • redirectUrl  – "/" for users, "/admin" for admins
 *   POST /api/auth/google/login      – Google ID token → JWT + refresh token (role-aware)
 *   POST /api/auth/refresh           – Refresh access token
 *   POST /api/auth/logout            – Logout (client-side token removal)
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // ── Unified email OTP ─────────────────────────────────────────────────────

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

    // ── Google OAuth ──────────────────────────────────────────────────────────

    @PostMapping("/google/login")
    public ApiResponse<AuthResponse> googleLogin(@Valid @RequestBody GoogleLoginRequest request) {
        AuthResponse response = authService.loginWithGoogle(request.getIdToken());
        return ApiResponse.ok("Login successful", response);
    }

    // ── Token management ──────────────────────────────────────────────────────

    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refreshAccessToken(request.getRefreshToken());
        return ApiResponse.ok("Token refreshed successfully", response);
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        return ApiResponse.ok("Logout successful. Please remove the token from your client.", null);
    }
}
