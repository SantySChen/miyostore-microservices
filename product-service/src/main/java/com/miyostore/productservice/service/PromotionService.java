package com.miyostore.productservice.service;

import com.miyostore.productservice.dto.ActivePromotionResponse;
import com.miyostore.productservice.dto.PromotionItemRequest;
import com.miyostore.productservice.dto.PromotionItemResponse;
import com.miyostore.productservice.dto.PromotionRequest;
import com.miyostore.productservice.dto.PromotionResponse;
import com.miyostore.productservice.entity.Promotion;

import java.util.List;

public interface PromotionService {

    PromotionResponse createPromotion(PromotionRequest request);

    PromotionResponse updatePromotion(String id, PromotionRequest request);

    void deletePromotion(String id);

    PromotionResponse getPromotionById(String id);

    List<PromotionResponse> getAllPromotions();

    List<PromotionResponse> getActivePromotions();

    /**
     * Returns active promotions enriched with participating product summaries.
     * Used by the public /active endpoint for banners, badges, etc.
     */
    List<ActivePromotionResponse> getActivePromotionsWithProducts();

    /** Returns all currently active Promotion entities (used internally by ProductService). */
    List<Promotion> findCurrentlyActive();

    // ── Per-item management ───────────────────────────────────────────────────

    /** List all items (targets + their individual discounts) for a promotion. */
    List<PromotionItemResponse> getItems(String promotionId);

    /**
     * Add or update items in a promotion.
     * If a targetId already exists its value is overwritten; new targetIds are appended.
     * This is how you select which products join the promotion and set per-product discounts.
     */
    List<PromotionItemResponse> addOrUpdateItems(String promotionId, List<PromotionItemRequest> items);

    /**
     * Remove a specific target (product / SKU / category) from the promotion.
     */
    void removeItem(String promotionId, String targetId);
}
