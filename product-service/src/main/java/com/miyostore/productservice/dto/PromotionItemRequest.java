package com.miyostore.productservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Represents one item (product / SKU / category) to be added to a promotion,
 * with an optional per-item discount that overrides the campaign default.
 *
 * Example use-cases:
 *   { "targetId": "prod_abc", "value": 20 }  →  Product abc gets 20% off
 *   { "targetId": "prod_xyz" }               →  Product xyz uses the campaign defaultValue
 */
@Data
public class PromotionItemRequest {

    @NotBlank(message = "targetId is required")
    private String targetId;

    /**
     * Per-item discount value (percentage or fixed amount, matching the promotion type).
     * If null, the campaign-level {@code defaultValue} is applied to this item.
     */
    private BigDecimal value;
}

