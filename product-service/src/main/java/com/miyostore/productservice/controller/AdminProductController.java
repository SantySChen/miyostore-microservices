package com.miyostore.productservice.controller;

import com.fasterxml.jackson.annotation.JsonView;
import com.miyostore.common.response.ApiResponse;
import com.miyostore.common.config.JsonViews;
import com.miyostore.productservice.dto.ProductSummaryResponse;
import com.miyostore.productservice.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin-only mirror of the ProductSummaryResponse endpoints.
 * Responses include the {@code externalUrl} field that is hidden from public callers.
 */
@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class AdminProductController {

    private final ProductService productService;

    @JsonView(JsonViews.Admin.class)
    @GetMapping("/top-selling")
    public ApiResponse<List<ProductSummaryResponse>> getTopSelling(
            @RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.ok(productService.getTopSelling(Math.min(limit, 100)));
    }

    @JsonView(JsonViews.Admin.class)
    @GetMapping("/newest")
    public ApiResponse<List<ProductSummaryResponse>> getNewest(
            @RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.ok(productService.getNewest(Math.min(limit, 100)));
    }

    @JsonView(JsonViews.Admin.class)
    @GetMapping("/summary")
    public ApiResponse<Page<ProductSummaryResponse>> getProductSummaries(
            @RequestParam(required = false) String categoryId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.ok(productService.getProductSummaries(categoryId, pageable));
    }

    @JsonView(JsonViews.Admin.class)
    @GetMapping("/on-promotion")
    public ApiResponse<Page<ProductSummaryResponse>> getProductsOnPromotion(
            @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.ok(productService.getProductsOnPromotion(pageable));
    }

    @JsonView(JsonViews.Admin.class)
    @GetMapping("/by-category/{categoryId}")
    public ApiResponse<Page<ProductSummaryResponse>> getProductsByCategory(
            @PathVariable String categoryId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.ok(productService.getProductsByCategory(categoryId, pageable));
    }

    @JsonView(JsonViews.Admin.class)
    @GetMapping("/search")
    public ApiResponse<List<ProductSummaryResponse>> searchProducts(@RequestParam String keyword) {
        return ApiResponse.ok(productService.searchProducts(keyword));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteProduct(@PathVariable String id) {
        productService.deleteProduct(id);
        return ApiResponse.ok("Product deleted", null);
    }
}

