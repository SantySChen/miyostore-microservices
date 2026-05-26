package com.miyostore.userservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Stores Email OTP verification codes.
 * One active (non-used) code per email at a time.
 * Tracks attempt count to enforce the 5-attempt limit.
 */
@Entity
@Table(
    name = "email_verification_codes",
    indexes = {
        @Index(name = "idx_otp_email", columnList = "email"),
        @Index(name = "idx_otp_expires_at", columnList = "expiresAt")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailVerificationCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Target email address */
    @Column(nullable = false, length = 100)
    private String email;

    /** 6-digit OTP code */
    @Column(nullable = false, length = 6)
    private String code;

    /** When the code was created – used for 60-second resend cooldown */
    @Column(nullable = false)
    private LocalDateTime createdAt;

    /** When the code expires (createdAt + 5 minutes) */
    @Column(nullable = false)
    private LocalDateTime expiresAt;

    /** Number of failed verification attempts for this code */
    @Column(nullable = false)
    @Builder.Default
    private int attemptCount = 0;

    /** True once the code has been successfully consumed */
    @Column(nullable = false)
    @Builder.Default
    private boolean used = false;
}

