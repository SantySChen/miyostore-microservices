package com.miyostore.orderservice.controller;

import com.fasterxml.jackson.annotation.JsonView;
import com.miyostore.common.config.JsonViews;
import com.miyostore.common.exception.BusinessException;
import com.miyostore.common.response.ApiResponse;
import com.miyostore.orderservice.dto.OrderResponse;
import com.miyostore.orderservice.dto.UpdateOrderStatusRequest;
import com.miyostore.orderservice.entity.Order;
import com.miyostore.orderservice.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

/**
 * Admin-only order endpoints.
 * Requires X-User-Roles: ROLE_ADMIN header (injected by api-gateway JWT filter).
 */
@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderService orderService;

    private void requireAdmin(String rolesHeader) {
        if (rolesHeader == null || !rolesHeader.contains("ROLE_ADMIN")) {
            throw new BusinessException("Access denied: admin only");
        }
    }

    @JsonView(JsonViews.Admin.class)
    @GetMapping
    public ApiResponse<Page<OrderResponse>> getAllOrders(
            @RequestHeader("X-User-Roles") String rolesHeader,
            @RequestParam(required = false) Order.OrderStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        requireAdmin(rolesHeader);
        return ApiResponse.ok(orderService.getAllOrders(status, pageable));
    }

    @JsonView(JsonViews.Admin.class)
    @GetMapping("/{orderId}")
    public ApiResponse<OrderResponse> getOrderById(
            @RequestHeader("X-User-Roles") String rolesHeader,
            @PathVariable Long orderId) {
        requireAdmin(rolesHeader);
        return ApiResponse.ok(orderService.getOrderByIdAdmin(orderId));
    }

    @JsonView(JsonViews.Admin.class)
    @PatchMapping("/{orderId}/status")
    public ApiResponse<OrderResponse> updateOrderStatus(
            @RequestHeader("X-User-Roles") String rolesHeader,
            @PathVariable Long orderId,
            @Valid @RequestBody UpdateOrderStatusRequest request) {
        requireAdmin(rolesHeader);
        return ApiResponse.ok("Order updated", orderService.updateOrderStatus(orderId, request));
    }
}

