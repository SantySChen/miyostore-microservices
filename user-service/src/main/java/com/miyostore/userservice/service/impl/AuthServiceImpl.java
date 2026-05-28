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
 * Unified passwordless authentication implementation.
 *
 * Single email OTP flow for all roles:
 *   sendEmailCode  →  loginWithEmailCode
 *   - If the user has ROLE_ADMIN → admin-expiry JWT + redirectUrl "/admin"
 *   - Otherwise               → user-expiry  JWT + redirectUrl "/"
 *
 * Google OAuth flow (role-aware):
 *   loginWithGoogle → redirectUrl determined by roles
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String REDIRECT_ADMIN = "/admin";
    private static final String REDIRECT_USER  = "/";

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

    // ── Unified email OTP flow ───────────────────────────────────────────────

    @Override
    public void sendEmailCode(String email) {
        // Send OTP to anyone – no role restriction at send stage.
        // New emails will get an account created on first successful login.
        emailOtpService.sendCode(email);
    }

    @Override
    @Transactional
    public AuthResponse loginWithEmailCode(String email, String code) {
        emailOtpService.verifyAndConsume(email, code);

        User user = findOrCreateByEmail(email);
        boolean isAdmin = user.getRoles().contains(User.Role.ROLE_ADMIN);

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        long expiry = isAdmin ? adminExpirationMs : userExpirationMs;
        String token = jwtTokenProvider.generateToken(userDetails, expiry);

        return buildResponse(user, token, isAdmin ? REDIRECT_ADMIN : REDIRECT_USER);
    }

    // ── Google OAuth (role-aware) ────────────────────────────────────────────

    @Override
    @Transactional
    public AuthResponse loginWithGoogle(String idTokenString) {
        GoogleUserInfo info = googleAuthService.verify(idTokenString);

        User user = userRepository
                .findByAuthProviderAndProviderId(User.AuthProvider.GOOGLE, info.sub())
                .orElseGet(() -> userRepository.findByEmail(info.email())
                        .map(existing -> {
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

        boolean isAdmin = user.getRoles().contains(User.Role.ROLE_ADMIN);
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        long expiry = isAdmin ? adminExpirationMs : userExpirationMs;
        String token = jwtTokenProvider.generateToken(userDetails, expiry);

        return buildResponse(user, token, isAdmin ? REDIRECT_ADMIN : REDIRECT_USER);
    }

    // ── Refresh token ────────────────────────────────────────────────────────

    @Override
    @Transactional
    public AuthResponse refreshAccessToken(String refreshTokenString) {
        RefreshToken refreshToken = refreshTokenService.verifyRefreshToken(refreshTokenString);
        User user = refreshToken.getUser();

        boolean isAdmin = user.getRoles().contains(User.Role.ROLE_ADMIN);
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        long expiry = isAdmin ? adminExpirationMs : userExpirationMs;
        String newAccessToken = jwtTokenProvider.generateToken(userDetails, expiry);

        Set<String> roles = user.getRoles().stream()
                .map(User.Role::name)
                .collect(Collectors.toSet());

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshTokenString)
                .userId(user.getId())
                .email(user.getEmail())
                .username(user.getUsername())
                .roles(roles)
                .authProvider(user.getAuthProvider().name())
                .redirectUrl(isAdmin ? REDIRECT_ADMIN : REDIRECT_USER)
                .build();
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

    private AuthResponse buildResponse(User user, String token, String redirectUrl) {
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
                .redirectUrl(redirectUrl)
                .build();
    }
}
