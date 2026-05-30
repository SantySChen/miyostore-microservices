package com.miyostore.productservice.controller;

import com.miyostore.common.response.ApiResponse;
import com.miyostore.productservice.dto.ProductRequest;
import com.miyostore.productservice.dto.ProductResponse;
import com.miyostore.productservice.dto.ProductSummaryResponse;
import com.miyostore.productservice.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping("/summary")
    public ApiResponse<List<ProductSummaryResponse>> getProductSummaries(
            @RequestParam(required = false) String categoryId) {
        return ApiResponse.ok(productService.getProductSummaries(categoryId));
    }

    @GetMapping("/on-promotion")
    public ApiResponse<List<ProductSummaryResponse>> getProductsOnPromotion() {
        return ApiResponse.ok(productService.getProductsOnPromotion());
    }

    @GetMapping("/by-root-category/{rootCategoryId}")
    public ApiResponse<List<ProductSummaryResponse>> getProductsByRootCategory(
            @PathVariable String rootCategoryId) {
        return ApiResponse.ok(productService.getProductsByRootCategory(rootCategoryId));
    }

    @GetMapping("/by-root-category/{rootCategoryId}/sub/{subCategoryId}")
    public ApiResponse<List<ProductSummaryResponse>> getProductsBySubCategory(
            @PathVariable String rootCategoryId,
            @PathVariable String subCategoryId) {
        return ApiResponse.ok(productService.getProductsBySubCategory(subCategoryId));
    }

    @GetMapping
    public ApiResponse<List<ProductResponse>> getProducts(
            @RequestParam(required = false) String categoryId) {
        return ApiResponse.ok(productService.getProducts(categoryId));
    }

    @GetMapping("/search")
    public ApiResponse<List<ProductResponse>> searchProducts(@RequestParam String keyword) {
        return ApiResponse.ok(productService.searchProducts(keyword));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductResponse> getProductById(@PathVariable String id) {
        return ApiResponse.ok(productService.getProductById(id));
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