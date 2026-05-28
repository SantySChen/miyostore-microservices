package com.miyostore.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

/**
 * Response returned after a successful passwordless login.
 * Contains the JWT access token, refresh token, and basic user info.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    private String accessToken;

    private String refreshToken;

    @Builder.Default
    private String tokenType = "Bearer";

    private Long userId;
    private String email;
    private String username;

    /** Granted authorities, e.g. ["ROLE_USER"] or ["ROLE_USER","ROLE_ADMIN"] */
    private Set<String> roles;

    /** Auth provider used for this login – LOCAL or GOOGLE */
    private String authProvider;

    /**
     * Frontend redirect hint after login.
     * "/admin" for ROLE_ADMIN users, "/" for regular users.
     */
    private String redirectUrl;
}

