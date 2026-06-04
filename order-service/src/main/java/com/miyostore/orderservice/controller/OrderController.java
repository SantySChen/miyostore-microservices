package com.miyostore.orderservice.controller;

import com.fasterxml.jackson.annotation.JsonView;
import com.miyostore.common.config.JsonViews;
import com.miyostore.common.response.ApiResponse;
import com.miyostore.orderservice.dto.CreateOrderRequest;
import com.miyostore.orderservice.dto.OrderResponse;
import com.miyostore.orderservice.entity.Order;
import com.miyostore.orderservice.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * Handles order endpoints.
 * User identity is extracted from X-User-Id and X-User-Email headers (set by api-gateway).
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @JsonView(JsonViews.Public.class)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OrderResponse> createOrder(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Email") String userEmail,
            @Valid @RequestBody CreateOrderRequest request) {
        return ApiResponse.ok("Order placed successfully",
                orderService.createOrder(userId, userEmail, request));
    }

    @JsonView(JsonViews.Public.class)
    @GetMapping
    public ApiResponse<Page<OrderResponse>> getOrders(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam(required = false) Order.OrderStatus status,
            @PageableDefault(size = 10) Pageable pageable) {
        if (status != null) {
            return ApiResponse.ok(orderService.getOrdersByStatus(userId, status, pageable));
        }
        return ApiResponse.ok(orderService.getOrders(userId, pageable));
    }

    @JsonView(JsonViews.Public.class)
    @GetMapping("/{orderId}")
    public ApiResponse<OrderResponse> getOrderById(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long orderId) {
        return ApiResponse.ok(orderService.getOrderById(userId, orderId));
    }

    @JsonView(JsonViews.Public.class)
    @PatchMapping("/{orderId}/cancel")
    public ApiResponse<OrderResponse> cancelOrder(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long orderId) {
        return ApiResponse.ok("Order cancelled",
                orderService.cancelOrder(userId, orderId));
    }
}
