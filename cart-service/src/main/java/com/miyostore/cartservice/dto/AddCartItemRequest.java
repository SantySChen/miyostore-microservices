package com.miyostore.cartservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Request body for adding an item to cart.
 */
@Data
public class AddCartItemRequest {

    @NotBlank(message = "Product ID is required")
    private String productId;

    @NotBlank(message = "SKU ID is required")
    private String skuId;

    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;
}