package com.miyostore.productservice.entity;

import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.index.TextIndexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.TextScore;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Product entity stored in MongoDB.
 * Contains nested SKUs with promotion support.
 */
@Document(collection = "products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {

    @Id
    private String id;

    @TextIndexed(weight = 10)
    private String name;

    private String brand;

    @TextIndexed(weight = 1)
    private String description;

    @Indexed
    private String categoryId;

    @TextIndexed(weight = 5)
    private List<String> tags;

    // Main product images
    private List<String> images;

    // Defines attribute dimensions and their possible values
    // e.g. {"颜色": ["红色", "绿色"], "尺寸": ["S", "M", "L"]}
    private Map<String, List<String>> attributeOptions;

    // Optional external links
    private List<String> externalUrls;

    private List<Sku> skus;

    @Builder.Default
    private Boolean active = true;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    /**
     * SKU represents a specific variant of a product.
     * e.g. 红色/S, 蓝色/M
     */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Sku {

        private String skuId;

        // e.g. {"颜色": "红色", "尺寸": "S"}
        // Empty map means no variants
        private Map<String, String> attributes;

        private BigDecimal price;

        @Builder.Default
        private Integer sold = 0;

        // SKU-specific images (different colors = different images)
        private List<String> imageUrls;

        // null means no active promotion
        private Promotion promotion;

        /** false = this variant is disabled (out of stock / discontinued) */
        @Builder.Default
        private Boolean active = true;
    }

    /**
     * Promotion nested inside SKU.
     * Supports percentage discount, fixed discount, and limited-time sales.
     */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Promotion {

        private PromotionType type;

        // Discount value: percentage (20 = 20% off) or fixed amount ($20 off)
        // null for LIMITED_TIME
        private BigDecimal value;

        private LocalDateTime startTime;

        private LocalDateTime endTime;

        @Builder.Default
        private Boolean available = true;
    }

    public enum PromotionType {
        PERCENTAGE,    // e.g. 20% off
        FIXED,         // e.g. $20 off
        LIMITED_TIME   // only available during time window, out of stock after
    }
}