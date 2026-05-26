package com.miyostore.cartservice.dto;

import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * Request body for updating cart item quantity.
 */
@Data
public class UpdateCartItemRequest {

    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;
}
