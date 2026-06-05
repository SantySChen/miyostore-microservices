package com.miyostore.orderservice.dto;

import com.fasterxml.jackson.annotation.JsonView;
import com.miyostore.common.config.JsonViews;
import com.miyostore.orderservice.entity.Order;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Response body for order details.
 */
@Data
public class OrderResponse {

    private Long id;
    private Long userId;
    private String userEmail;
    private List<OrderItemResponse> items;
    private BigDecimal totalAmount;
    private Order.OrderStatus status;
    private String shippingAddress;
    private String contactName;
    private String phoneCountryCode;
    private String phoneNumber;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    public static class OrderItemResponse {
        private Long id;
        private String productId;
        private String productName;
        private String skuId;
        private Map<String, String> skuAttributes;
        private BigDecimal unitPrice;
        private Integer quantity;
        private BigDecimal subtotal;
        @JsonView(JsonViews.Admin.class)
        private List<String> externalUrls;
    }
}
