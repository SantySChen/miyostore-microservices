package com.miyostore.productservice.controller;

import com.fasterxml.jackson.annotation.JsonView;
import com.miyostore.common.response.ApiResponse;
import com.miyostore.productservice.config.JsonViews;
import com.miyostore.productservice.dto.ProductRequest;
import com.miyostore.productservice.dto.ProductResponse;
import com.miyostore.productservice.dto.ProductSearchResult;
import com.miyostore.productservice.dto.ProductSummaryResponse;
import com.miyostore.productservice.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @JsonView(JsonViews.Public.class)
    @GetMapping("/top-selling")
    public ApiResponse<List<ProductSummaryResponse>> getTopSelling(
            @RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.ok(productService.getTopSelling(Math.min(limit, 100)));
    }

    @JsonView(JsonViews.Public.class)
    @GetMapping("/newest")
    public ApiResponse<List<ProductSummaryResponse>> getNewest(
            @RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.ok(productService.getNewest(Math.min(limit, 100)));
    }

    @JsonView(JsonViews.Public.class)
    @GetMapping("/summary")
    public ApiResponse<Page<ProductSummaryResponse>> getProductSummaries(
            @RequestParam(required = false) String categoryId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.ok(productService.getProductSummaries(categoryId, pageable));
    }

    @JsonView(JsonViews.Public.class)
    @GetMapping("/on-promotion")
    public ApiResponse<Page<ProductSummaryResponse>> getProductsOnPromotion(
            @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.ok(productService.getProductsOnPromotion(pageable));
    }

    @JsonView(JsonViews.Public.class)
    @GetMapping("/by-category/{categoryId}")
    public ApiResponse<Page<ProductSummaryResponse>> getProductsByCategory(
            @PathVariable String categoryId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.ok(productService.getProductsByCategory(categoryId, pageable));
    }

    @GetMapping
    public ApiResponse<List<ProductResponse>> getProducts(
            @RequestParam(required = false) String categoryId) {
        return ApiResponse.ok(productService.getProducts(categoryId));
    }

    @GetMapping("/autocomplete")
    public ApiResponse<List<ProductSearchResult>> autocomplete(
            @RequestParam String q,
            @RequestParam(defaultValue = "10") int limit) {
        return ApiResponse.ok(productService.autocomplete(q, Math.min(limit, 20)));
    }

    @JsonView(JsonViews.Public.class)
    @GetMapping("/search")
    public ApiResponse<List<ProductSummaryResponse>> searchProducts(@RequestParam String keyword) {
        return ApiResponse.ok(productService.searchProducts(keyword));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductResponse> getProductById(@PathVariable String id) {
        return ApiResponse.ok(productService.getProductById(id));
    }

    @PostMapping("/batch")
    public ApiResponse<List<ProductResponse>> getProductsByIds(@RequestBody List<String> ids) {
        return ApiResponse.ok(productService.getProductsByIds(ids));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ProductResponse> createProduct(@Valid @RequestBody ProductRequest request) {
        return ApiResponse.ok("Product created", productService.createProduct(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<ProductResponse> updateProduct(
            @PathVariable String id, @Valid @RequestBody ProductRequest request) {
        return ApiResponse.ok("Product updated", productService.updateProduct(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteProduct(@PathVariable String id) {
        productService.deleteProduct(id);
        return ApiResponse.ok("Product deleted", null);
    }
}