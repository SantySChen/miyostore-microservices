package com.miyostore.notificationservice.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Sends transactional emails via Resend HTTP API.
 * Consistent with user-service email sending approach.
 */
@Slf4j
@Service
public class EmailService {

    private static final String RESEND_API_URL = "https://api.resend.com/emails";

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${RESEND_API_KEY:}")
    private String resendApiKey;

    @Value("${app.email.from:noreply@miyostore.com}")
    private String fromAddress;

    @Value("${app.admin.email:admin@miyostore.com}")
    private String adminEmail;

    public void sendWelcomeEmail(String to, String username) {
        String subject = "Welcome to MiyoStore, " + username + "!";
        String body = "Hi " + username + ",\n\n"
                + "Thank you for registering at MiyoStore!\n\n"
                + "Start shopping now at miyostore.com\n\n"
                + "Happy shopping!\n"
                + "MiyoStore Team";
        send(to, subject, body);
    }

    public void sendOrderConfirmationEmail(String to, Long orderId, BigDecimal total) {
        String subject = "Your MiyoStore Order #" + orderId + " is confirmed";
        String body = "Thank you for your order!\n\n"
                + "Order ID: #" + orderId + "\n"
                + "Total Amount: $" + total + "\n\n"
                + "We will notify you when your order is shipped.\n\n"
                + "MiyoStore Team";
        send(to, subject, body);
    }

    public void sendAdminOrderNotification(Long orderId, String userEmail, BigDecimal total) {
        String subject = "[MiyoStore Admin] New Order #" + orderId + " received";
        String body = "A new order has been placed.\n\n"
                + "Order ID: #" + orderId + "\n"
                + "Customer: " + userEmail + "\n"
                + "Total Amount: $" + total + "\n\n"
                + "Please log in to the admin panel to review the order.\n\n"
                + "MiyoStore System";
        send(adminEmail, subject, body);
    }

    private void send(String to, String subject, String body) {
        try {
            Map<String, Object> payload = Map.of(
                    "from", fromAddress,
                    "to", List.of(to),
                    "subject", subject,
                    "text", body
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(resendApiKey);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);
            restTemplate.postForEntity(RESEND_API_URL, request, String.class);
            log.info("Email sent to {}", to);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }
}
