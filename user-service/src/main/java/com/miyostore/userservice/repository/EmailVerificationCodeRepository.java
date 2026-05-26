package com.miyostore.userservice.repository;

import com.miyostore.userservice.entity.EmailVerificationCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Repository for Email OTP codes.
 */
public interface EmailVerificationCodeRepository extends JpaRepository<EmailVerificationCode, Long> {

    /** Returns the most recently created code for a given email (regardless of used/expired state). */
    Optional<EmailVerificationCode> findTopByEmailOrderByCreatedAtDesc(String email);

    /** Deletes all codes for an email (called before inserting a new one). */
    @Modifying
    @Transactional
    void deleteByEmail(String email);

    /** Scheduled cleanup – removes all expired codes. */
    @Modifying
    @Transactional
    void deleteByExpiresAtBefore(LocalDateTime dateTime);
}

