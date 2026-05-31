package com.miyostore.orderservice.messaging;

import com.miyostore.common.event.OrderCompletedEvent;
import com.miyostore.common.event.OrderPlacedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Publishes order events to RabbitMQ.
 * notification-service listens and sends confirmation email.
 * product-service listens and updates SKU sold counts on completion.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public static final String EXCHANGE          = "miyostore.events";
    public static final String KEY_ORDER         = "order.placed";
    public static final String KEY_ORDER_COMPLETED = "order.completed";

    public void publishOrderPlaced(OrderPlacedEvent event) {
        log.info("Publishing OrderPlacedEvent for orderId={}", event.getOrderId());
        rabbitTemplate.convertAndSend(EXCHANGE, KEY_ORDER, event);
    }

    public void publishOrderCompleted(OrderCompletedEvent event) {
        log.info("Publishing OrderCompletedEvent for orderId={}", event.getOrderId());
        rabbitTemplate.convertAndSend(EXCHANGE, KEY_ORDER_COMPLETED, event);
    }
}