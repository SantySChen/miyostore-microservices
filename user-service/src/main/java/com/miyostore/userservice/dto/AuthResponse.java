package com.miyostore.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response returned after a successful passwordless login.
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

    /** User's role: "ROLE_USER" or "ROLE_ADMIN" */
    private String role;

    /** Auth provider used for this login – LOCAL or GOOGLE */
    private String authProvider;

    /**
     * Frontend redirect hint after login.
     * "/admin" for ROLE_ADMIN, "/" for ROLE_USER.
     */
    private String redirectUrl;
}
