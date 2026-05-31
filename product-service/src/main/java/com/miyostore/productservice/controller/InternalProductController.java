package com.miyostore.productservice.controller;

import com.miyostore.common.response.ApiResponse;
import com.miyostore.productservice.dto.UpdateSkuSoldRequest;
import com.miyostore.productservice.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * Internal endpoints — NOT routed through the API Gateway.
 * Only accessible by other microservices within the same private network.
 */
@Slf4j
@RestController
@RequestMapping("/internal/products")
@RequiredArgsConstructor
public class InternalProductController {

    private final ProductService productService;

    /**
     * Called by order-service when an order is completed.
     * Increments skus[].sold for each ordered SKU.
     */
    @PostMapping("/sku-sold")
    public ApiResponse<Void> updateSkuSold(@RequestBody UpdateSkuSoldRequest request) {
        log.info("Internal: updating sold count for {} item(s)",
                request.getItems() == null ? 0 : request.getItems().size());
        productService.updateSkuSold(request);
        return ApiResponse.ok("SKU sold counts updated", null);
    }
}

