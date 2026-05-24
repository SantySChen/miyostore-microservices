package com.miyomart.cartservice.controller;

import com.miyomart.cartservice.dto.AddCartItemRequest;
import com.miyomart.cartservice.dto.CartResponse;
import com.miyomart.cartservice.dto.UpdateCartItemRequest;
import com.miyomart.cartservice.service.CartService;
import com.miyomart.common.response.ApiResponse;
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

    @GetMapping
    public ApiResponse<CartResponse> getCart(
            @RequestHeader("X-User-Id") Long userId) {
        return ApiResponse.ok(cartService.getCart(userId));
    }

    @PostMapping("/items")
    public ApiResponse<CartResponse> addItem(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody AddCartItemRequest request) {
        return ApiResponse.ok("Item added to cart", cartService.addItem(userId, request));
    }

    @PatchMapping("/items/{productId}/skus/{skuId}")
    public ApiResponse<CartResponse> updateItem(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable String productId,
            @PathVariable String skuId,
            @Valid @RequestBody UpdateCartItemRequest request) {
        return ApiResponse.ok("Cart updated", cartService.updateItem(userId, productId, skuId, request));
    }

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