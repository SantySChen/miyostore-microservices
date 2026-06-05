package com.miyostore.orderservice.client;

import com.miyostore.common.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Feign client to call cart-service.
 * Used to fetch cart items when placing an order, then clear the cart.
 */
@FeignClient(name = "cart-service", url = "${cart.service.url}")
public interface CartServiceClient {

    @GetMapping("/api/cart")
    ApiResponse<CartResponse> getCart(@RequestHeader("X-User-Id") Long userId);

    @DeleteMapping("/api/cart")
    void clearCart(@RequestHeader("X-User-Id") Long userId);

    record CartResponse(
            String cartId,
            Long userId,
            List<CartItemResponse> items,
            BigDecimal totalPrice,
            Integer totalItems
    ) {}

    record CartItemResponse(
            String productId,
            String skuId,
            String productName,
            Map<String, String> skuAttributes,
            String imageUrl,
            List<String> externalUrls,
            Integer quantity,
            BigDecimal originalPrice,
            BigDecimal effectivePrice,
            Boolean onPromotion,
            Boolean inStock,
            BigDecimal subtotal
    ) {}
}
