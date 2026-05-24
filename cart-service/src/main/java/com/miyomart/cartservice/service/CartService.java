package com.miyomart.cartservice.service;

import com.miyomart.cartservice.dto.AddCartItemRequest;
import com.miyomart.cartservice.dto.CartResponse;
import com.miyomart.cartservice.dto.UpdateCartItemRequest;

/**
 * Handles shopping cart operations.
 */
public interface CartService {

    // Get cart with real-time prices from product-service
    CartResponse getCart(Long userId);

    // Add item or increase quantity if already exists
    CartResponse addItem(Long userId, AddCartItemRequest request);

    // Update quantity of a specific item
    CartResponse updateItem(Long userId, String productId, String skuId,
                            UpdateCartItemRequest request);

    // Remove a specific item from cart
    CartResponse removeItem(Long userId, String productId, String skuId);

    // Clear all items after order is placed
    void clearCart(Long userId);
}