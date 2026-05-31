package com.miyostore.orderservice.client;

import com.miyostore.common.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Feign client to call product-service.
 * Used to validate products and update SKU sold counts when an order is completed.
 */
@FeignClient(name = "product-service", url = "${product.service.url}")
public interface ProductServiceClient {

    @GetMapping("/api/products/{id}")
    ApiResponse<ProductResponse> getProductById(@PathVariable String id);

    /**
     * Internal endpoint — increments skus[].sold when order is completed.
     */
    @PostMapping("/internal/products/sku-sold")
    ApiResponse<Void> updateSkuSold(@RequestBody UpdateSkuSoldRequest request);

    record ProductResponse(
            String id,
            String name,
            List<SkuResponse> skus
    ) {}

    record SkuResponse(
            String skuId,
            Map<String, String> attributes,
            BigDecimal originalPrice,
            BigDecimal effectivePrice,
            Integer sold,
            List<String> imageUrls,
            Boolean inStock,
            Boolean onPromotion
    ) {}

    record UpdateSkuSoldRequest(List<Item> items) {
        public record Item(String productId, String skuId, Integer quantity) {}
    }
}

