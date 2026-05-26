package com.miyostore.userservice.repository;

import com.miyostore.userservice.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repository for User entity.
 * Provides database operations for user management.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    // For OAuth login - find user by provider + providerId
    Optional<User> findByAuthProviderAndProviderId(User.AuthProvider authProvider, String providerId);
}