package com.miyostore.common.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

/**
 * Event published to RabbitMQ when an order status changes to COMPLETED.
 * Consumed by product-service to increment SKU sold counts.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderCompletedEvent {

    private Long orderId;

    /** Items in the completed order. */
    private List<OrderItemDetail> items;

    @Builder.Default
    private Instant occurredAt = Instant.now();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItemDetail {
        private String productId;
        private String skuId;
        private Integer quantity;
    }
}

