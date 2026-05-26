package com.miyostore.userservice.service;

import com.miyostore.userservice.dto.GoogleUserInfo;

/**
 * Verifies a Google ID token issued by the front-end after Google Sign-In.
 */
public interface GoogleAuthService {

    /**
     * Validates {@code idToken} against Google's public keys.
     *
     * @return parsed user info on success
     * @throws com.miyostore.common.exception.BusinessException if the token is invalid
     */
    GoogleUserInfo verify(String idToken);
}

