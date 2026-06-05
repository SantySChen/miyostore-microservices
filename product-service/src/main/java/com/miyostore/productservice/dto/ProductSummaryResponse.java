package com.miyostore.productservice.dto;

import com.fasterxml.jackson.annotation.JsonView;
import com.miyostore.common.config.JsonViews;
import com.miyostore.productservice.entity.Product;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Lightweight product response for listing / card views.
 * Each SKU image falls back to the product's first image if the SKU has none.
 */
@Data
public class ProductSummaryResponse {

    private String id;
    private String name;
    private String brand;

    /** First product-level image (fallback for SKUs without images). */
    private String image;

    /** e.g. {"颜色": ["红色", "绿色"], "尺寸": ["S", "M", "L"]} — drives variant selectors on card. */
    private Map<String, List<String>> attributeOptions;

    /** Optional external links (e.g. supplier or product page URLs). */
    @JsonView(JsonViews.Admin.class)
    private List<String> externalUrls;

    private List<SkuSummary> skus;

    @Data
    public static class SkuSummary {
        private String skuId;

        /** e.g. {"颜色": "红色", "尺寸": "S"} — used for variant selectors on cards. */
        private Map<String, String> attributes;

        private BigDecimal price;
        private Integer sold;

        /** First image: SKU-specific if available, otherwise falls back to product image. */
        private String image;

        private Product.Promotion promotion;

        /** false = variant disabled, frontend should grey out this option. */
        private Boolean active;
    }
}

