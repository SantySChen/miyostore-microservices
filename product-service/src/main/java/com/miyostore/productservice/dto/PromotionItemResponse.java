package com.miyostore.productservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Response DTO for a single item in a promotion.
 * {@code value} is null when the item uses the campaign-level defaultValue.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PromotionItemResponse {

    private String targetId;

    /**
     * Item-level discount override.
     * Null means this item inherits the campaign's defaultValue.
     */
    private BigDecimal value;
}

