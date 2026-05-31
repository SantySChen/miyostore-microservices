package com.miyostore.productservice.entity;

import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Campaign-level promotion that can cover multiple products, categories, or SKUs.
 *
 * Scope determines what targetIds mean:
 *   STORE_WIDE  – applies to everything; items ignored
 *   CATEGORY    – items[].targetId = categoryId
 *   PRODUCT     – items[].targetId = productId
 *   SKU         – items[].targetId = skuId
 *
 * Per-item discount:
 *   Each PromotionItem may carry its own {@code value}. If null, the promotion-level
 *   {@code defaultValue} is used as fallback. This allows different discount rates
 *   for different products/SKUs within the same campaign.
 *
 * Priority when multiple promotions apply to a SKU:
 *   SKU > PRODUCT > CATEGORY > STORE_WIDE  (most specific wins)
 */
@Document(collection = "promotions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Promotion {

    @Id
    private String id;

    private String name;

    private PromotionType type;

    /**
     * Default discount value for the whole promotion (percentage or fixed amount).
     * Used when a PromotionItem does not specify its own value.
     * Null for LIMITED_TIME.
     */
    private BigDecimal defaultValue;

    private LocalDateTime startTime;
    private LocalDateTime endTime;

    private Scope scope;

    /**
     * Participating targets with optional per-item discount overrides.
     * Empty / null for STORE_WIDE.
     *
     * Each item holds:
     *   - targetId : productId / skuId / categoryId depending on scope
     *   - value    : item-level discount; if null → falls back to defaultValue
     */
    @Builder.Default
    private List<PromotionItem> items = new java.util.ArrayList<>();

    @Builder.Default
    private Boolean active = true;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    // ─�� Nested classes ───────────────────────────────────────────────────────

    /**
     * Represents one participant (product / SKU / category) in a promotion,
     * optionally with its own discount value that overrides the campaign default.
     */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PromotionItem {

        /** productId / skuId / categoryId — depends on Promotion.scope */
        private String targetId;

        /**
         * Per-item discount override. If null, the promotion's defaultValue is used.
         * Allows e.g. Product A 20% off, Product B 30% off in the same campaign.
         */
        private BigDecimal value;
    }

    // ── Enums ────────────────────────────────────────────────────────────────

    public enum PromotionType {
        PERCENTAGE,   // e.g. 20% off
        FIXED,        // e.g. ¥20 off
        LIMITED_TIME  // no price change; item unavailable after window ends
    }

    public enum Scope {
        STORE_WIDE(3),
        CATEGORY(2),
        PRODUCT(1),
        SKU(0);        // most specific

        /** Lower value = higher priority when resolving conflicts. */
        public final int priority;

        Scope(int priority) { this.priority = priority; }
    }
}


