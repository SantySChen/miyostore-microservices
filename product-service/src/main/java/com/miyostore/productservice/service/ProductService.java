package com.miyostore.productservice.service;

import com.miyostore.productservice.dto.ProductRequest;
import com.miyostore.productservice.dto.ProductResponse;
import com.miyostore.productservice.dto.ProductSearchResult;
import com.miyostore.productservice.dto.ProductSummaryResponse;
import com.miyostore.productservice.dto.UpdateSkuSoldRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Handles product management operations.
 */
public interface ProductService {

    ProductResponse createProduct(ProductRequest request);

    ProductResponse updateProduct(String id, ProductRequest request);

    void deleteProduct(String id);

    ProductResponse getProductById(String id);

    // Full response — no pagination needed
    List<ProductResponse> getProducts(String categoryId);

    // Search by keyword — ranked by name > tags > description > promotion > sold
    List<ProductSummaryResponse> searchProducts(String keyword);

    // Autocomplete — lightweight, max 10 results, for instant search dropdown
    List<ProductSearchResult> autocomplete(String query, int limit);

    // Summary (card view) — paginated for infinite scroll
    Page<ProductSummaryResponse> getProductsOnPromotion(Pageable pageable);

    Page<ProductSummaryResponse> getProductSummaries(String categoryId, Pageable pageable);

    /**
     * Returns paginated product summaries for the given category and all its descendants,
     * regardless of level (root / sub / leaf).
     */
    Page<ProductSummaryResponse> getProductsByCategory(String categoryId, Pageable pageable);

    List<ProductResponse> getProductsByIds(List<String> ids);

    /** Top N products sorted by total SKU sold (sum of all skus.sold). */
    List<ProductSummaryResponse> getTopSelling(int limit);

    /** Latest N products sorted by createdAt descending. */
    List<ProductSummaryResponse> getNewest(int limit);

    /**
     * Returns product summaries for the given product IDs.
     * Used by the promotions endpoint to embed participating products.
     */
    List<ProductSummaryResponse> getProductSummariesByIds(List<String> ids);

    /**
     * Returns product summaries for products that own at least one of the given SKU IDs.
     * Used by the promotions endpoint (SKU-scope campaigns).
     */
    List<ProductSummaryResponse> getProductSummariesBySkuIds(List<String> skuIds);

    /**
     * Returns product summaries for products in any of the given category IDs.
     * Used by the promotions endpoint (CATEGORY-scope campaigns).
     */
    List<ProductSummaryResponse> getProductSummariesByCategoryIds(List<String> categoryIds);

    /**
     * Increments skus[].sold for each item when an order is completed.
     * Called internally by order-service via HTTP.
     */
    void updateSkuSold(UpdateSkuSoldRequest request);
}