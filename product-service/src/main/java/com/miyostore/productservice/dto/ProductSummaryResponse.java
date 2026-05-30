package com.miyostore.productservice.dto;

import com.miyostore.productservice.entity.Product;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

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

    private List<SkuSummary> skus;

    @Data
    public static class SkuSummary {
        private String skuId;
        private BigDecimal price;
        private Integer sold;

        /** First image: SKU-specific if available, otherwise falls back to product image. */
        private String image;

        private Product.Promotion promotion;
    }
}

