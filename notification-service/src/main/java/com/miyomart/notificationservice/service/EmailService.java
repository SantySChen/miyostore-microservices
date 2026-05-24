package com.miyomart.notificationservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Handles email sending for notifications.
 * Triggered by RabbitMQ events from other services.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    public void sendWelcomeEmail(String to, String username) {
        String subject = "Welcome to MiyoMart, " + username + "!";
        String body = "Hi " + username + ",\n\n"
                + "Thank you for registering at MiyoMart!\n\n"
                + "Start shopping now at miyomart.com\n\n"
                + "Happy shopping!\n"
                + "MiyoMart Team";
        sendEmail(to, subject, body);
    }

    public void sendOrderConfirmationEmail(String to, Long orderId, BigDecimal total) {
        String subject = "Your MiyoMart Order #" + orderId + " is confirmed";
        String body = "Thank you for your order!\n\n"
                + "Order ID: #" + orderId + "\n"
                + "Total Amount: $" + total + "\n\n"
                + "We will notify you when your order is shipped.\n\n"
                + "MiyoMart Team";
        sendEmail(to, subject, body);
    }

    private void sendEmail(String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Email sent to {}", to);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }
}