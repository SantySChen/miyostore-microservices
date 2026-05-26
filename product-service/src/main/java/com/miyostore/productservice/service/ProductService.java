package com.miyostore.productservice.service;

import com.miyostore.productservice.dto.ProductRequest;
import com.miyostore.productservice.dto.ProductResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Handles product management operations.
 */
public interface ProductService {

    ProductResponse createProduct(ProductRequest request);

    ProductResponse updateProduct(String id, ProductRequest request);

    void deleteProduct(String id);

    ProductResponse getProductById(String id);

    // List products with optional category filter
    Page<ProductResponse> getProducts(String categoryId, Pageable pageable);

    // Search products by keyword
    Page<ProductResponse> searchProducts(String keyword, Pageable pageable);
}