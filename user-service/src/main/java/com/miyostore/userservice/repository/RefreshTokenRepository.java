package com.miyostore.userservice.repository;

import com.miyostore.userservice.entity.RefreshToken;
import com.miyostore.userservice.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repository for RefreshToken entity.
 */
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByToken(String token);

    /**
     * Delete all refresh tokens for a user (useful for logout all devices).
     */
    void deleteByUser(User user);

    /**
     * Delete all expired or revoked tokens for cleanup.
     */
    void deleteByRevokedTrueOrExpiresAtBefore(java.time.LocalDateTime now);
}

