package com.miyostore.userservice.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * Sends transactional emails via Resend HTTP API (no SMTP – works on Render).
 *
 * When {@code app.email.mock=true} (local profile) the code is only logged,
 * so no real API key is required during development.
 */
@Slf4j
@Service
public class EmailService {

    private static final String RESEND_API_URL = "https://api.resend.com/emails";

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${app.email.from:noreply@miyostore.com}")
    private String fromAddress;

    @Value("${app.email.mock:false}")
    private boolean mockMode;

    @Value("${RESEND_API_KEY:}")
    private String resendApiKey;

    /**
     * Sends a 6-digit verification code to {@code to}.
     */
    public void sendVerificationCode(String to, String code) {
        if (mockMode) {
            log.info("[MOCK EMAIL] Verification code for {}: {}", to, code);
            return;
        }

        String body =
            "Hi,\n\n" +
            "Your MiyoStore verification code is:\n\n" +
            "  " + code + "\n\n" +
            "This code is valid for 5 minutes. Do not share it with anyone.\n\n" +
            "If you did not request this code, you can safely ignore this email.\n\n" +
            "– The MiyoStore Team";

        Map<String, Object> payload = Map.of(
            "from", fromAddress,
            "to", List.of(to),
            "subject", "MiyoStore – Your verification code",
            "text", body
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(resendApiKey);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);
        restTemplate.postForEntity(RESEND_API_URL, request, String.class);
        log.debug("Verification code sent to {}", to);
    }
}

