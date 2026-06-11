package com.miyostore.orderservice.messaging;

import com.miyostore.common.event.OrderPlacedEvent;
import com.miyostore.orderservice.client.CartServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Handles post-commit side effects after an order is successfully saved to the DB.
 *
 * Using @TransactionalEventListener(phase = AFTER_COMMIT) guarantees:
 *  1. DB transaction is already committed before any side effect runs.
 *  2. Failures in clearCart or RabbitMQ publishing can NEVER roll back the saved order.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderPostCommitHandler {

    private final CartServiceClient cartServiceClient;
    private final OrderEventPublisher eventPublisher;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOrderCreated(OrderCreatedApplicationEvent event) {
        // 1. Clear the cart — safe to fail, order is already saved
        try {
            cartServiceClient.clearCart(event.getUserId());
        } catch (Exception e) {
            log.warn("Failed to clear cart for userId={} after order={}: {}",
                    event.getUserId(), event.getOrderId(), e.getMessage());
        }

        // 2. Publish RabbitMQ event to trigger confirmation email — safe to fail
        try {
            List<OrderPlacedEvent.OrderItemDetail> itemDetails = event.getItems().stream()
                    .map(i -> OrderPlacedEvent.OrderItemDetail.builder()
                            .productName(i.productName())
                            .quantity(i.quantity())
                            .subtotal(i.subtotal())
                            .build())
                    .collect(Collectors.toList());

            eventPublisher.publishOrderPlaced(OrderPlacedEvent.builder()
                    .orderId(event.getOrderId())
                    .userId(event.getUserId())
                    .userEmail(event.getUserEmail())
                    .totalAmount(event.getTotalAmount())
                    .items(itemDetails)
                    .shippingAddress(event.getShippingAddress())
                    .contactName(event.getContactName())
                    .phoneCountryCode(event.getPhoneCountryCode())
                    .phoneNumber(event.getPhoneNumber())
                    .build());
        } catch (Exception e) {
            log.warn("Failed to publish OrderPlacedEvent for orderId={}: {}",
                    event.getOrderId(), e.getMessage());
        }
    }
}

