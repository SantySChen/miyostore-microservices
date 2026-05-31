package com.miyostore.productservice.dto;

import com.miyostore.productservice.entity.Promotion;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Public-facing response for active promotions.
 * Includes lightweight product summaries so clients can render
 * promotion banners / badges without extra round-trips.
 */
@Data
public class ActivePromotionResponse {

    private String id;
    private String name;
    private Promotion.PromotionType type;
    /** Campaign-level default discount value. */
    private BigDecimal defaultValue;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Promotion.Scope scope;

    /**
     * Product summaries participating in this promotion.
     * Empty for STORE_WIDE scope (applies to everything).
     */
    private List<ProductSummaryResponse> products;
}

