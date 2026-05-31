package com.miyostore.productservice.controller;

import com.miyostore.common.response.ApiResponse;
import com.miyostore.productservice.dto.ActivePromotionResponse;
import com.miyostore.productservice.dto.PromotionItemRequest;
import com.miyostore.productservice.dto.PromotionItemResponse;
import com.miyostore.productservice.dto.PromotionRequest;
import com.miyostore.productservice.dto.PromotionResponse;
import com.miyostore.productservice.service.PromotionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/promotions")
@RequiredArgsConstructor
public class PromotionController {

    private final PromotionService promotionService;

    /** Public: anyone can see active promotions with their participating product summaries. */
    @GetMapping("/active")
    public ApiResponse<List<ActivePromotionResponse>> getActivePromotions() {
        return ApiResponse.ok(promotionService.getActivePromotionsWithProducts());
    }

    /** Admin only */
    @GetMapping
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ApiResponse<List<PromotionResponse>> getAllPromotions() {
        return ApiResponse.ok(promotionService.getAllPromotions());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ApiResponse<PromotionResponse> getPromotionById(@PathVariable String id) {
        return ApiResponse.ok(promotionService.getPromotionById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ApiResponse<PromotionResponse> createPromotion(@Valid @RequestBody PromotionRequest request) {
        return ApiResponse.ok("Promotion created", promotionService.createPromotion(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ApiResponse<PromotionResponse> updatePromotion(
            @PathVariable String id, @Valid @RequestBody PromotionRequest request) {
        return ApiResponse.ok("Promotion updated", promotionService.updatePromotion(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ApiResponse<Void> deletePromotion(@PathVariable String id) {
        promotionService.deletePromotion(id);
        return ApiResponse.ok("Promotion deleted", null);
    }

    // ── Per-item (product) management ────────────────────────────────────────

    /**
     * GET /api/promotions/{id}/items
     * List all products/SKUs in this promotion with their individual discount values.
     */
    @GetMapping("/{id}/items")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ApiResponse<List<PromotionItemResponse>> getItems(@PathVariable String id) {
        return ApiResponse.ok(promotionService.getItems(id));
    }

    /**
     * POST /api/promotions/{id}/items
     * Add or update one or more products/SKUs in this promotion.
     * Each item can carry its own discount value (overrides the campaign default).
     * If a product is already in the promotion, its discount is updated.
     *
     * Request body example (different discounts per product):
     * [
     *   { "targetId": "prod_abc", "value": 20 },   <- 20% off for product abc
     *   { "targetId": "prod_xyz", "value": 30 },   <- 30% off for product xyz
     *   { "targetId": "prod_def" }                 <- uses campaign defaultValue
     * ]
     */
    @PostMapping("/{id}/items")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ApiResponse<List<PromotionItemResponse>> addOrUpdateItems(
            @PathVariable String id,
            @Valid @RequestBody List<PromotionItemRequest> items) {
        return ApiResponse.ok("Items updated", promotionService.addOrUpdateItems(id, items));
    }

    /**
     * DELETE /api/promotions/{id}/items/{targetId}
     * Remove a specific product/SKU/category from this promotion.
     */
    @DeleteMapping("/{id}/items/{targetId}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ApiResponse<Void> removeItem(
            @PathVariable String id,
            @PathVariable String targetId) {
        promotionService.removeItem(id, targetId);
        return ApiResponse.ok("Item removed from promotion", null);
    }
}
