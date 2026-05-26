package com.miyostore.userservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Request body for Google OAuth login – client sends the ID token it received from Google Sign-In.
 */
@Data
public class GoogleLoginRequest {

    @NotBlank(message = "Google ID token is required")
    private String idToken;
}

