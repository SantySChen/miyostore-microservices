package com.miyostore.orderservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Request body for placing a new order.
 * Cart items are fetched automatically from cart-service.
 */
@Data
public class CreateOrderRequest {

    @NotBlank(message = "Shipping address is required")
    private String shippingAddress;
}