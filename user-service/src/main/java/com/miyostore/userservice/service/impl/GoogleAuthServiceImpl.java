package com.miyostore.userservice.service.impl;

import com.miyostore.common.exception.BusinessException;
import com.miyostore.userservice.dto.GoogleUserInfo;
import com.miyostore.userservice.service.GoogleAuthService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Verifies a Google ID token by calling Google's public tokeninfo endpoint.
 *
 * Flow:
 *   GET https://oauth2.googleapis.com/tokeninfo?id_token={idToken}
 *   → Google validates the signature and returns the token claims as JSON.
 *   → We additionally verify that the "aud" matches our configured client-id.
 *
 * No Google SDK required – uses the RestTemplate already on the classpath via Spring Web.
 */
@Slf4j
@Service
public class GoogleAuthServiceImpl implements GoogleAuthService {

    private static final String TOKENINFO_URL =
            "https://oauth2.googleapis.com/tokeninfo?id_token=";

    @Value("${app.google.client-id}")
    private String googleClientId;

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public GoogleUserInfo verify(String idTokenString) {
        try {
            ResponseEntity<Map> response =
                    restTemplate.getForEntity(TOKENINFO_URL + idTokenString, Map.class);

            Map<?, ?> claims = response.getBody();
            if (claims == null) {
                throw new BusinessException("Invalid Google ID token: empty response from Google.");
            }

            // Verify the token was issued for this application
            String aud = (String) claims.get("aud");
            if (!googleClientId.equals(aud)) {
                throw new BusinessException("Invalid Google ID token: audience mismatch.");
            }

            String sub   = (String) claims.get("sub");
            String email = (String) claims.get("email");
            String name  = (String) claims.get("name");

            if (email == null) {
                throw new BusinessException("Google account does not expose an email address.");
            }
            if (name == null || name.isBlank()) {
                name = email.split("@")[0];
            }

            return new GoogleUserInfo(sub, email, name);

        } catch (BusinessException e) {
            throw e;
        } catch (HttpClientErrorException e) {
            // Google returns 4xx when the token is invalid/expired
            log.warn("Google tokeninfo rejected the token: {}", e.getStatusCode());
            throw new BusinessException("Invalid or expired Google ID token.");
        } catch (Exception e) {
            log.error("Google ID token verification error", e);
            throw new BusinessException("Failed to verify Google token. Please try again.");
        }
    }
}

