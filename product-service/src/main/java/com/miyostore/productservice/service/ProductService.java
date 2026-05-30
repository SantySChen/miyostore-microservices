package com.miyostore.productservice.service;

import com.miyostore.productservice.dto.ProductRequest;
import com.miyostore.productservice.dto.ProductResponse;
import com.miyostore.productservice.dto.ProductSummaryResponse;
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

    // Get products that have at least one SKU with a currently active promotion
    Page<ProductSummaryResponse> getProductsOnPromotion(Pageable pageable);

    // Lightweight summary listing (card view)
    Page<ProductSummaryResponse> getProductSummaries(String categoryId, Pageable pageable);

    // Products in a root category and all its subcategories
    Page<ProductSummaryResponse> getProductsByRootCategory(String rootCategoryId, Pageable pageable);

    // Products in a second-level category and all its children
    Page<ProductSummaryResponse> getProductsBySubCategory(String subCategoryId, Pageable pageable);
}