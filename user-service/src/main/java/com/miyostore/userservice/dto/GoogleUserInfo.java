package com.miyostore.userservice.dto;

/**
 * Parsed claims from a verified Google ID token.
 */
public record GoogleUserInfo(String sub, String email, String name) {}

