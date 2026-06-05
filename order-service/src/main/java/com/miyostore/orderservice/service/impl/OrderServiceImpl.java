package com.miyostore.orderservice.service.impl;

import com.miyostore.common.event.OrderPlacedEvent;
import com.miyostore.common.exception.BusinessException;
import com.miyostore.common.exception.ResourceNotFoundException;
import com.miyostore.orderservice.client.CartServiceClient;
import com.miyostore.orderservice.client.ProductServiceClient;
import com.miyostore.orderservice.dto.CreateOrderRequest;
import com.miyostore.orderservice.dto.OrderResponse;
import com.miyostore.orderservice.dto.UpdateOrderStatusRequest;
import com.miyostore.orderservice.entity.Order;
import com.miyostore.orderservice.entity.OrderItem;
import com.miyostore.orderservice.messaging.OrderEventPublisher;
import com.miyostore.orderservice.repository.OrderRepository;
import com.miyostore.orderservice.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Implementation of OrderService.
 * Fetches cart items, creates order, then clears cart and publishes event.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final CartServiceClient cartServiceClient;
    private final OrderEventPublisher eventPublisher;
    private final ProductServiceClient productServiceClient;

    @Override
    @Transactional
    public OrderResponse createOrder(Long userId, String userEmail, CreateOrderRequest request) {
        // Fetch cart items from cart-service
        CartServiceClient.CartResponse cart = cartServiceClient
                .getCart(userId).getData();

        if (cart == null || cart.items() == null || cart.items().isEmpty()) {
            throw new BusinessException("Cart is empty");
        }


        // Build order items from cart
        List<OrderItem> orderItems = cart.items().stream()
                .map(item -> OrderItem.builder()
                        .productId(item.productId())
                        .productName(item.productName())
                        .skuId(item.skuId())
                        .skuAttributes(item.skuAttributes())
                        .unitPrice(item.effectivePrice())
                        .quantity(item.quantity())
                        .subtotal(item.subtotal())
                        .externalUrls(item.externalUrls())
                        .build())
                .collect(Collectors.toList());

        // Create order
        Order order = Order.builder()
                .userId(userId)
                .userEmail(userEmail)
                .totalAmount(cart.totalPrice())
                .shippingAddress(request.getShippingAddress())
                .contactName(request.getContactName())
                .phoneCountryCode(request.getPhoneCountryCode())
                .phoneNumber(request.getPhoneNumber())
                .build();

        // Link items to order
        orderItems.forEach(item -> item.setOrder(order));
        order.setItems(orderItems);

        Order saved = orderRepository.save(order);

        // Clear cart after order placed
        try {
            cartServiceClient.clearCart(userId);
        } catch (Exception e) {
            log.warn("Failed to clear cart for userId={}: {}", userId, e.getMessage());
        }

        // Publish event to notify user via email
        List<OrderPlacedEvent.OrderItemDetail> itemDetails = saved.getItems().stream()
                .map(item -> OrderPlacedEvent.OrderItemDetail.builder()
                        .productName(item.getProductName())
                        .quantity(item.getQuantity())
                        .subtotal(item.getSubtotal())
                        .build())
                .collect(Collectors.toList());

        eventPublisher.publishOrderPlaced(OrderPlacedEvent.builder()
                .orderId(saved.getId())
                .userId(userId)
                .userEmail(userEmail)
                .totalAmount(saved.getTotalAmount())
                .items(itemDetails)
                .shippingAddress(saved.getShippingAddress())
                .contactName(saved.getContactName())
                .phoneCountryCode(saved.getPhoneCountryCode())
                .phoneNumber(saved.getPhoneNumber())
                .build());

        return mapToResponse(saved);
    }

    @Override
    public Page<OrderResponse> getOrders(Long userId, Pageable pageable) {
        return orderRepository.findByUserId(userId, pageable)
                .map(this::mapToResponse);
    }

    @Override
    public Page<OrderResponse> getOrdersByStatus(Long userId,
                                                 Order.OrderStatus status,
                                                 Pageable pageable) {
        return orderRepository.findByUserIdAndStatus(userId, status, pageable)
                .map(this::mapToResponse);
    }

    @Override
    public OrderResponse getOrderById(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));

        if (!order.getUserId().equals(userId)) {
            throw new BusinessException("Access denied");
        }

        return mapToResponse(order);
    }

    @Override
    @Transactional
    public OrderResponse cancelOrder(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));

        if (!order.getUserId().equals(userId)) {
            throw new BusinessException("Access denied");
        }

        if (order.getStatus() != Order.OrderStatus.PENDING) {
            throw new BusinessException("Only pending orders can be cancelled");
        }

        order.setStatus(Order.OrderStatus.CANCELLED);
        return mapToResponse(orderRepository.save(order));
    }

    @Override
    public Page<OrderResponse> getAllOrders(Order.OrderStatus status, Pageable pageable) {
        if (status != null) {
            return orderRepository.findByStatus(status, pageable).map(this::mapToResponse);
        }
        return orderRepository.findAll(pageable).map(this::mapToResponse);
    }

    @Override
    public OrderResponse getOrderByIdAdmin(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        return mapToResponse(order);
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, UpdateOrderStatusRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        order.setStatus(request.getStatus());
        Order saved = orderRepository.save(order);

        // When order is completed, call product-service to increment SKU sold counts
        if (request.getStatus() == Order.OrderStatus.COMPLETED && saved.getItems() != null) {
            try {
                List<ProductServiceClient.UpdateSkuSoldRequest.Item> items = saved.getItems().stream()
                        .map(item -> new ProductServiceClient.UpdateSkuSoldRequest.Item(
                                item.getProductId(), item.getSkuId(), item.getQuantity()))
                        .collect(Collectors.toList());
                productServiceClient.updateSkuSold(
                        new ProductServiceClient.UpdateSkuSoldRequest(items));
                log.info("Updated SKU sold counts for orderId={}", saved.getId());
            } catch (Exception e) {
                log.warn("Failed to update SKU sold counts for orderId={}: {}", saved.getId(), e.getMessage());
            }
        }

        return mapToResponse(saved);
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private OrderResponse mapToResponse(Order order) {
        OrderResponse response = new OrderResponse();
        response.setId(order.getId());
        response.setUserId(order.getUserId());
        response.setUserEmail(order.getUserEmail());
        response.setTotalAmount(order.getTotalAmount());
        response.setStatus(order.getStatus());
        response.setShippingAddress(order.getShippingAddress());
        response.setContactName(order.getContactName());
        response.setPhoneCountryCode(order.getPhoneCountryCode());
        response.setPhoneNumber(order.getPhoneNumber());
        response.setCreatedAt(order.getCreatedAt());
        response.setUpdatedAt(order.getUpdatedAt());

        if (order.getItems() != null) {
            List<OrderResponse.OrderItemResponse> itemResponses = order.getItems()
                    .stream()
                    .map(item -> {
                        OrderResponse.OrderItemResponse itemResponse =
                                new OrderResponse.OrderItemResponse();
                        itemResponse.setId(item.getId());
                        itemResponse.setProductId(item.getProductId());
                        itemResponse.setProductName(item.getProductName());
                        itemResponse.setSkuId(item.getSkuId());
                        itemResponse.setSkuAttributes(item.getSkuAttributes());
                        itemResponse.setUnitPrice(item.getUnitPrice());
                        itemResponse.setQuantity(item.getQuantity());
                        itemResponse.setSubtotal(item.getSubtotal());
                        itemResponse.setExternalUrls(item.getExternalUrls());
                        return itemResponse;
                    })
                    .collect(Collectors.toList());
            response.setItems(itemResponses);
        }

        return response;
    }
}
