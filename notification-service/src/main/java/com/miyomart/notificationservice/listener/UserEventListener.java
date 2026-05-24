package com.miyomart.notificationservice.listener;

import com.miyomart.common.event.UserRegisteredEvent;
import com.miyomart.notificationservice.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Listens for user events from RabbitMQ.
 * Sends welcome email when a new user registers.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserEventListener {

    private final EmailService emailService;

    @RabbitListener(queues = "notification.user.registered")
    public void handleUserRegistered(UserRegisteredEvent event) {
        log.info("Received UserRegisteredEvent for {}", event.getEmail());
        emailService.sendWelcomeEmail(event.getEmail(), event.getUsername());
    }
}
