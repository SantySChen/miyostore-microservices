package com.miyostore.productservice.dto;

import com.miyostore.productservice.entity.Product;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Response body for product details.
 * Includes computed fields like effective price and promotion status.
 */
@Data
public class ProductResponse {

    private String id;
    private String name;
    private String brand;
    private String description;
    private String categoryId;
    private List<String> tags;
    private List<String> images;
    /** e.g. {"颜色": ["红色", "绿色"], "尺寸": ["S", "M", "L"]} */
    private Map<String, List<String>> attributeOptions;
    private List<String> externalUrls;
    private List<SkuResponse> skus;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    public static class SkuResponse {
        private String skuId;
        private Map<String, String> attributes;
        private BigDecimal originalPrice;
        private BigDecimal effectivePrice;   // price after promotion
        private Integer sold;
        private List<String> imageUrls;
        private Boolean active;              // false = variant disabled (grey out on frontend)
        private Boolean inStock;             // false if LIMITED_TIME expired
        private Boolean onPromotion;         // true if promotion is active now
        private Product.Promotion promotion;
    }
}
