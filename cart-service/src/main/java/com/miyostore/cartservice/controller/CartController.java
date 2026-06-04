package com.miyostore.cartservice.controller;

import com.fasterxml.jackson.annotation.JsonView;
import com.miyostore.cartservice.dto.AddCartItemRequest;
import com.miyostore.cartservice.dto.CartResponse;
import com.miyostore.cartservice.dto.UpdateCartItemRequest;
import com.miyostore.cartservice.service.CartService;
import com.miyostore.common.config.JsonViews;
import com.miyostore.common.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * Handles shopping cart endpoints.
 * User identity is extracted from X-User-Id header (set by api-gateway).
 */
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @JsonView(JsonViews.Public.class)
    @GetMapping
    public ApiResponse<CartResponse> getCart(
            @RequestHeader("X-User-Id") Long userId) {
        return ApiResponse.ok(cartService.getCart(userId));
    }

    @JsonView(JsonViews.Public.class)
    @PostMapping("/items")
    public ApiResponse<CartResponse> addItem(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody AddCartItemRequest request) {
        return ApiResponse.ok("Item added to cart", cartService.addItem(userId, request));
    }

    @JsonView(JsonViews.Public.class)
    @PatchMapping("/items/{productId}/skus/{skuId}")
    public ApiResponse<CartResponse> updateItem(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable String productId,
            @PathVariable String skuId,
            @Valid @RequestBody UpdateCartItemRequest request) {
        return ApiResponse.ok("Cart updated", cartService.updateItem(userId, productId, skuId, request));
    }

    @JsonView(JsonViews.Public.class)
    @DeleteMapping("/items/{productId}/skus/{skuId}")
    public ApiResponse<CartResponse> removeItem(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable String productId,
            @PathVariable String skuId) {
        return ApiResponse.ok("Item removed", cartService.removeItem(userId, productId, skuId));
    }

    @DeleteMapping
    public ApiResponse<Void> clearCart(
            @RequestHeader("X-User-Id") Long userId) {
        cartService.clearCart(userId);
        return ApiResponse.ok("Cart cleared", null);
    }
}