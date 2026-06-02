package com.miyostore.common.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Event published to RabbitMQ when an order is successfully placed.
 * Consumed by notification-service to send confirmation email.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderPlacedEvent {
    private Long orderId;
    private Long userId;
    private String userEmail;
    private BigDecimal totalAmount;
    private List<OrderItemDetail> items;

    /** 收货地址 */
    private String shippingAddress;
    /** 收件联系人姓名 */
    private String contactName;
    /** 国家/地区电话区号，例如 +86 */
    private String phoneCountryCode;
    /** 联系电话（不含区号） */
    private String phoneNumber;

    @Builder.Default
    private Instant occurredAt = Instant.now();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItemDetail {
        private String productName;
        private Integer quantity;
        private BigDecimal subtotal;
    }
}
