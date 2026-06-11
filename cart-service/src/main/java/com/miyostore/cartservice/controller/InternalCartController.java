package com.miyostore.cartservice.controller;

import com.miyostore.cartservice.service.CartService;
import com.miyostore.cartservice.dto.CartResponse;
import com.miyostore.common.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * Internal endpoints for service-to-service communication.
 * NOT exposed through the API Gateway.
 * Returns full CartResponse including Admin-only fields (e.g. externalUrls).
 */
@RestController
@RequestMapping("/internal/cart")
@RequiredArgsConstructor
public class InternalCartController {

    private final CartService cartService;

    /**
     * Fetches a user's cart for internal service use (e.g. order-service creating an order).
     * Unlike the public GET /api/cart, this endpoint is NOT filtered by @JsonView,
     * so all fields including externalUrls are serialized.
     *
     * @param userId the user whose cart to fetch
     */
    @GetMapping("/{userId}")
    public ApiResponse<CartResponse> getCartInternal(@PathVariable Long userId) {
        return ApiResponse.ok(cartService.getCart(userId));
    }
}

