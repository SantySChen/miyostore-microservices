package com.miyostore.cartservice.dto;

import com.fasterxml.jackson.annotation.JsonView;
import com.miyostore.common.config.JsonViews;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Response body for cart details.
 * Includes real-time price and stock info from product-service.
 */
@Data
public class CartResponse {

    private String cartId;
    private Long userId;
    private List<CartItemResponse> items;
    private BigDecimal totalPrice;
    private Integer totalItems;

    @Data
    public static class CartItemResponse {
        private String productId;
        private String skuId;
        private String productName;
        private Map<String, String> skuAttributes;
        private String imageUrl;
        @JsonView(JsonViews.Admin.class)
        private List<String> externalUrls;
        private Integer quantity;

        // Real-time data from product-service
        private BigDecimal originalPrice;
        private BigDecimal effectivePrice;
        private Boolean onPromotion;
        private Boolean inStock;
        private BigDecimal subtotal;  // effectivePrice * quantity
    }
}
