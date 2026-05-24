package com.miyomart.orderservice.service;

import com.miyomart.orderservice.dto.CreateOrderRequest;
import com.miyomart.orderservice.dto.OrderResponse;
import com.miyomart.orderservice.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Handles order management operations.
 */
public interface OrderService {

    // Place a new order from cart items
    OrderResponse createOrder(Long userId, String userEmail, CreateOrderRequest request);

    // Get all orders for a user
    Page<OrderResponse> getOrders(Long userId, Pageable pageable);

    // Get orders filtered by status
    Page<OrderResponse> getOrdersByStatus(Long userId, Order.OrderStatus status, Pageable pageable);

    // Get order detail
    OrderResponse getOrderById(Long userId, Long orderId);

    // Cancel an order
    OrderResponse cancelOrder(Long userId, Long orderId);
}
