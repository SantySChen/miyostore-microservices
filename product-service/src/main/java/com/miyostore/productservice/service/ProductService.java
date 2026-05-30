package com.miyostore.productservice.service;

import com.miyostore.productservice.dto.ProductRequest;
import com.miyostore.productservice.dto.ProductResponse;
import com.miyostore.productservice.dto.ProductSummaryResponse;

import java.util.List;

/**
 * Handles product management operations.
 */
public interface ProductService {

    ProductResponse createProduct(ProductRequest request);

    ProductResponse updateProduct(String id, ProductRequest request);

    void deleteProduct(String id);

    ProductResponse getProductById(String id);

    List<ProductResponse> getProducts(String categoryId);

    List<ProductResponse> searchProducts(String keyword);

    List<ProductSummaryResponse> getProductsOnPromotion();

    List<ProductSummaryResponse> getProductSummaries(String categoryId);

    List<ProductSummaryResponse> getProductsByRootCategory(String rootCategoryId);

    List<ProductSummaryResponse> getProductsBySubCategory(String subCategoryId);
}