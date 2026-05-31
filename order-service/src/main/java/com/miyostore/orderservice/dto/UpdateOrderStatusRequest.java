package com.miyostore.orderservice.dto;

import com.miyostore.orderservice.entity.Order;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Request body for admin to update order status.
 */
@Data
public class UpdateOrderStatusRequest {

    @NotNull(message = "Status is required")
    private Order.OrderStatus status;

    private String note;
}

