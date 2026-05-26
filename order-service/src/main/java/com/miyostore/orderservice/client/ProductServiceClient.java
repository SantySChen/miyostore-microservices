package com.miyostore.orderservice.client;

import com.miyostore.common.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Feign client to call product-service.
 * Used to validate products and get latest prices when placing an order.
 */
@FeignClient(name = "product-service", url = "${product.service.url}")
public interface ProductServiceClient {

    @GetMapping("/api/products/{id}")
    ApiResponse<ProductResponse> getProductById(@PathVariable String id);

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
}
