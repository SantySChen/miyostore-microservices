package com.miyostore.productservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Request body for creating or updating a product.
 */
@Data
public class ProductRequest {

    @NotBlank(message = "Product name is required")
    private String name;

    private String brand;

    private String description;

    @NotBlank(message = "Category is required")
    private String categoryId;

    private List<String> tags;

    private List<String> images;

    /** e.g. {"颜色": ["红色", "绿色"], "尺寸": ["S", "M", "L"]} */
    private Map<String, List<String>> attributeOptions;

    private List<String> externalUrls;

    /** Controls whether the product is visible. Defaults to true. */
    private Boolean active;

    @NotEmpty(message = "At least one SKU is required")
    @Valid
    private List<SkuRequest> skus;

    @Data
    public static class SkuRequest {
        private Map<String, String> attributes;

        @NotNull(message = "SKU price is required")
        private BigDecimal price;
        private List<String> imageUrls;
        private PromotionRequest promotion;

        /** Defaults to true. Set false to disable this variant without deleting it. */
        private Boolean active;
    }

    @Data
    public static class PromotionRequest {
        private String type;
        private BigDecimal value;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Boolean available;
    }
}
