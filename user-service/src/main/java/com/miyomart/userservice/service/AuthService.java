package com.miyomart.userservice.service;

import com.miyomart.userservice.dto.AuthResponse;
import com.miyomart.userservice.dto.LoginRequest;
import com.miyomart.userservice.dto.RegisterRequest;

/**
 * Handles user registration and authentication.
 */
public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}