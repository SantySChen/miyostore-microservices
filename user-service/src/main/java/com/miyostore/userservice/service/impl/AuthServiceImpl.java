package com.miyostore.userservice.service.impl;

import com.miyostore.common.exception.BusinessException;
import com.miyostore.userservice.dto.AuthResponse;
import com.miyostore.userservice.dto.GoogleUserInfo;
import com.miyostore.userservice.entity.RefreshToken;
import com.miyostore.userservice.entity.User;
import com.miyostore.userservice.repository.UserRepository;
import com.miyostore.userservice.security.JwtTokenProvider;
import com.miyostore.userservice.service.AuthService;
import com.miyostore.userservice.service.EmailOtpService;
import com.miyostore.userservice.service.GoogleAuthService;
import com.miyostore.userservice.service.RefreshTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Passwordless authentication implementation.
 *
 * Email OTP flow:
 *   sendEmailCode  →  loginWithEmailCode  (auto-creates account on first login)
 *
 * Google OAuth flow:
 *   loginWithGoogle (validates idToken, auto-binds/creates account by email)
 *
 * Admin flow (separate endpoints, email OTP only, 15-min JWT):
 *   sendAdminEmailCode  →  adminLoginWithEmailCode
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final EmailOtpService emailOtpService;
    private final GoogleAuthService googleAuthService;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserDetailsService userDetailsService;
    private final RefreshTokenService refreshTokenService;

    @Value("${app.jwt.user-expiration-ms}")
    private long userExpirationMs;

    @Value("${app.jwt.admin-expiration-ms}")
    private long adminExpirationMs;

    // ── Regular user ────────────────────────────────────────────────────────

    @Override
    public void sendEmailCode(String email) {
        emailOtpService.sendCode(email);
    }

    @Override
    @Transactional
    public AuthResponse loginWithEmailCode(String email, String code) {
        emailOtpService.verifyAndConsume(email, code);

        User user = findOrCreateByEmail(email);
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtTokenProvider.generateToken(userDetails, userExpirationMs);

        return buildResponse(user, token);
    }

    @Override
    @Transactional
    public AuthResponse loginWithGoogle(String idTokenString) {
        GoogleUserInfo info = googleAuthService.verify(idTokenString);

        // Try: find by Google sub → then by email → or create new account
        User user = userRepository
                .findByAuthProviderAndProviderId(User.AuthProvider.GOOGLE, info.sub())
                .orElseGet(() -> userRepository.findByEmail(info.email())
                        .map(existing -> {
                            // Bind Google to existing email-OTP account
                            existing.setAuthProvider(User.AuthProvider.GOOGLE);
                            existing.setProviderId(info.sub());
                            return userRepository.save(existing);
                        })
                        .orElseGet(() -> {
                            User newUser = User.builder()
                                    .email(info.email())
                                    .username(info.name())
                                    .authProvider(User.AuthProvider.GOOGLE)
                                    .providerId(info.sub())
                                    .build();
                            return userRepository.save(newUser);
                        }));

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtTokenProvider.generateToken(userDetails, userExpirationMs);

        return buildResponse(user, token);
    }

    @Override
    @Transactional
    public AuthResponse refreshAccessToken(String refreshTokenString) {
        // Verify refresh token
        RefreshToken refreshToken = refreshTokenService.verifyRefreshToken(refreshTokenString);
        User user = refreshToken.getUser();

        // Generate new access token
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String newAccessToken = jwtTokenProvider.generateToken(userDetails, userExpirationMs);

        // Return response with the same refresh token
        Set<String> roles = user.getRoles().stream()
                .map(User.Role::name)
                .collect(Collectors.toSet());

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshTokenString) // Reuse the same refresh token
                .userId(user.getId())
                .email(user.getEmail())
                .username(user.getUsername())
                .roles(roles)
                .authProvider(user.getAuthProvider().name())
                .build();
    }

    // ── Admin ────────────────────────────────────────────────────────────────

    @Override
    public void sendAdminEmailCode(String email) {
        boolean isAdmin = userRepository.findByEmail(email)
                .map(u -> u.getRoles().contains(User.Role.ROLE_ADMIN))
                .orElse(false);

        if (!isAdmin) {
            // Anti-enumeration: silently return without sending anything
            return;
        }

        emailOtpService.sendCode(email);
    }

    @Override
    @Transactional
    public AuthResponse adminLoginWithEmailCode(String email, String code) {
        // Check admin status BEFORE consuming the OTP to avoid burning a regular user's code
        User user = userRepository.findByEmail(email)
                .filter(u -> u.getEnabled() && u.getRoles().contains(User.Role.ROLE_ADMIN))
                .orElseThrow(() -> new BusinessException("Invalid credentials"));

        emailOtpService.verifyAndConsume(email, code);

        UserDetails userDetails = userDetailsService.loadUserByUsername(email);
        String token = jwtTokenProvider.generateToken(userDetails, adminExpirationMs);

        return buildResponse(user, token);
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    /** Returns the existing User or creates a new one on first OTP login. */
    private User findOrCreateByEmail(String email) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User newUser = User.builder()
                    .email(email)
                    .username(email.split("@")[0])
                    .authProvider(User.AuthProvider.LOCAL)
                    .build();
            return userRepository.save(newUser);
        });
    }

    private AuthResponse buildResponse(User user, String token) {
        // Generate refresh token
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);

        Set<String> roles = user.getRoles().stream()
                .map(User.Role::name)
                .collect(Collectors.toSet());

        return AuthResponse.builder()
                .accessToken(token)
                .refreshToken(refreshToken.getToken())
                .userId(user.getId())
                .email(user.getEmail())
                .username(user.getUsername())
                .roles(roles)
                .authProvider(user.getAuthProvider().name())
                .build();
    }
}

