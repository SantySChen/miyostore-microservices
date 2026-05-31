package com.miyostore.cartservice.client;

import com.miyostore.common.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Feign client to call product-service for real-time price and stock info.
 */
@FeignClient(name = "product-service", url = "${product.service.url}",
        fallbackFactory = ProductServiceClientFallbackFactory.class)
public interface ProductServiceClient {

    @GetMapping("/api/products/{id}")
    ApiResponse<ProductResponse> getProductById(@PathVariable String id);

    @PostMapping("/api/products/batch")
    ApiResponse<List<ProductResponse>> getProductsByIds(@RequestBody List<String> ids);

    /**
     * Simplified product response used by cart-service.
     * Only contains fields needed for cart display.
     */
    record ProductResponse(
            String id,
            String name,
            List<String> images,   // product-level images; cart uses only the first as fallback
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
            Boolean onPromotion,
            PromotionInfo promotion
    ) {}

    record PromotionInfo(
            String type,
            BigDecimal value,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Boolean available
    ) {}
}
