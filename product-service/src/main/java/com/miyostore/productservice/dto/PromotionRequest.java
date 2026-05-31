package com.miyostore.productservice.dto;

import com.miyostore.productservice.entity.Promotion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class PromotionRequest {

    @NotBlank(message = "Promotion name is required")
    private String name;

    @NotNull(message = "Promotion type is required")
    private Promotion.PromotionType type;

    /**
     * Campaign-level default discount value (percentage or fixed amount).
     * Used for items that do not carry their own value.
     * Omit for LIMITED_TIME.
     */
    private BigDecimal defaultValue;

    @NotNull(message = "Start time is required")
    private LocalDateTime startTime;

    @NotNull(message = "End time is required")
    private LocalDateTime endTime;

    @NotNull(message = "Scope is required")
    private Promotion.Scope scope;

    /**
     * Participating products / SKUs / categories.
     * Leave empty for STORE_WIDE.
     * Each entry may carry its own {@code value} to override the campaign default,
     * enabling different discount rates per product within the same promotion.
     */
    @Valid
    private List<PromotionItemRequest> items;

    private Boolean active;
}
