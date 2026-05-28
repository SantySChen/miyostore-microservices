package com.miyostore.userservice.service;

import com.miyostore.userservice.entity.RefreshToken;
import com.miyostore.userservice.entity.User;

/**
 * Service for managing refresh tokens.
 */
public interface RefreshTokenService {

    /**
     * Creates a new refresh token for the given user.
     * @param user The user to create a token for
     * @return The created refresh token entity
     */
    RefreshToken createRefreshToken(User user);

    /**
     * Validates and returns the refresh token.
     * @param token The refresh token string
     * @return The valid refresh token entity
     * @throws com.miyostore.common.exception.BusinessException if token is invalid, expired, or revoked
     */
    RefreshToken verifyRefreshToken(String token);

    /**
     * Revokes a refresh token (marks it as revoked).
     * @param token The token to revoke
     */
    void revokeToken(String token);

    /**
     * Revokes all refresh tokens for a user (logout from all devices).
     * @param user The user whose tokens should be revoked
     */
    void revokeAllUserTokens(User user);
}

