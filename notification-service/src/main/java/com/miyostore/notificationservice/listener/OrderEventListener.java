package com.miyostore.notificationservice.listener;

import com.miyostore.common.event.OrderPlacedEvent;
import com.miyostore.notificationservice.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Listens for order events from RabbitMQ.
 * Sends order confirmation email when an order is placed.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventListener {

    private final EmailService emailService;

    @RabbitListener(queues = "notification.order.placed")
    public void handleOrderPlaced(OrderPlacedEvent event) {
        log.info("Received OrderPlacedEvent for orderId={}", event.getOrderId());
        emailService.sendOrderConfirmationEmail(
                event.getUserEmail(),
                event.getOrderId(),
                event.getTotalAmount(),
                event.getItems(),
                event.getShippingAddress(),
                event.getContactName(),
                event.getPhoneCountryCode(),
                event.getPhoneNumber());
        emailService.sendAdminOrderNotification(
                event.getOrderId(),
                event.getUserEmail(),
                event.getTotalAmount(),
                event.getItems(),
                event.getShippingAddress(),
                event.getContactName(),
                event.getPhoneCountryCode(),
                event.getPhoneNumber());
    }
}