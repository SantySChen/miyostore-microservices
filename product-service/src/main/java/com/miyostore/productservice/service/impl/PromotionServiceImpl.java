package com.miyostore.productservice.service.impl;

import com.miyostore.common.exception.ResourceNotFoundException;
import com.miyostore.productservice.dto.ActivePromotionResponse;
import com.miyostore.productservice.dto.ProductSummaryResponse;
import com.miyostore.productservice.dto.PromotionItemRequest;
import com.miyostore.productservice.dto.PromotionItemResponse;
import com.miyostore.productservice.dto.PromotionRequest;
import com.miyostore.productservice.dto.PromotionResponse;
import com.miyostore.productservice.entity.Promotion;
import com.miyostore.productservice.repository.PromotionRepository;
import com.miyostore.productservice.service.ProductService;
import com.miyostore.productservice.service.PromotionService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PromotionServiceImpl implements PromotionService {

    private final PromotionRepository promotionRepository;

    // @Lazy breaks the potential circular dependency (ProductServiceImpl → PromotionRepository,
    // PromotionServiceImpl → ProductService)
    private final ProductService productService;

    @Autowired
    public PromotionServiceImpl(PromotionRepository promotionRepository,
                                 @Lazy ProductService productService) {
        this.promotionRepository = promotionRepository;
        this.productService = productService;
    }

    @Override
    public PromotionResponse createPromotion(PromotionRequest request) {
        Promotion promotion = mapToEntity(request);
        return mapToResponse(promotionRepository.save(promotion));
    }

    @Override
    public PromotionResponse updatePromotion(String id, PromotionRequest request) {
        Promotion existing = getEntityById(id);
        Promotion updated = mapToEntity(request);
        updated.setId(existing.getId());
        updated.setCreatedAt(existing.getCreatedAt());
        return mapToResponse(promotionRepository.save(updated));
    }

    @Override
    public void deletePromotion(String id) {
        promotionRepository.delete(getEntityById(id));
    }

    @Override
    public PromotionResponse getPromotionById(String id) {
        return mapToResponse(getEntityById(id));
    }

    @Override
    public List<PromotionResponse> getAllPromotions() {
        return promotionRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<PromotionResponse> getActivePromotions() {
        return findCurrentlyActive().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<ActivePromotionResponse> getActivePromotionsWithProducts() {
        return findCurrentlyActive().stream()
                .map(this::mapToActiveResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<Promotion> findCurrentlyActive() {
        return promotionRepository.findAllCurrentlyActive(LocalDateTime.now());
    }

    // ── Per-item management ───────────────────────────────────────────────────

    @Override
    public List<PromotionItemResponse> getItems(String promotionId) {
        Promotion promotion = getEntityById(promotionId);
        return toItemResponseList(promotion.getItems());
    }

    @Override
    public List<PromotionItemResponse> addOrUpdateItems(String promotionId,
                                                         List<PromotionItemRequest> requests) {
        Promotion promotion = getEntityById(promotionId);
        List<Promotion.PromotionItem> items = promotion.getItems();
        if (items == null) items = new ArrayList<>();

        for (PromotionItemRequest req : requests) {
            final String targetId = req.getTargetId();
            // Overwrite if already present, otherwise append
            boolean found = false;
            for (Promotion.PromotionItem item : items) {
                if (item.getTargetId().equals(targetId)) {
                    item.setValue(req.getValue());
                    found = true;
                    break;
                }
            }
            if (!found) {
                items.add(Promotion.PromotionItem.builder()
                        .targetId(targetId)
                        .value(req.getValue())
                        .build());
            }
        }

        promotion.setItems(items);
        promotionRepository.save(promotion);
        return toItemResponseList(items);
    }

    @Override
    public void removeItem(String promotionId, String targetId) {
        Promotion promotion = getEntityById(promotionId);
        List<Promotion.PromotionItem> items = promotion.getItems();
        if (items != null) {
            items.removeIf(item -> item.getTargetId().equals(targetId));
            promotion.setItems(items);
            promotionRepository.save(promotion);
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private Promotion getEntityById(String id) {
        return promotionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Promotion", id));
    }

    private Promotion mapToEntity(PromotionRequest req) {
        List<Promotion.PromotionItem> items = req.getItems() == null
                ? new ArrayList<>()
                : req.getItems().stream()
                    .map(r -> Promotion.PromotionItem.builder()
                            .targetId(r.getTargetId())
                            .value(r.getValue())
                            .build())
                    .collect(Collectors.toList());

        return Promotion.builder()
                .name(req.getName())
                .type(req.getType())
                .defaultValue(req.getDefaultValue())
                .startTime(req.getStartTime())
                .endTime(req.getEndTime())
                .scope(req.getScope())
                .items(items)
                .active(req.getActive() != null ? req.getActive() : true)
                .build();
    }

    private PromotionResponse mapToResponse(Promotion p) {
        PromotionResponse resp = new PromotionResponse();
        resp.setId(p.getId());
        resp.setName(p.getName());
        resp.setType(p.getType());
        resp.setDefaultValue(p.getDefaultValue());
        resp.setStartTime(p.getStartTime());
        resp.setEndTime(p.getEndTime());
        resp.setScope(p.getScope());
        resp.setItems(toItemResponseList(p.getItems()));
        resp.setActive(p.getActive());
        resp.setCreatedAt(p.getCreatedAt());
        resp.setUpdatedAt(p.getUpdatedAt());
        return resp;
    }

    private List<PromotionItemResponse> toItemResponseList(List<Promotion.PromotionItem> items) {
        if (items == null) return new ArrayList<>();
        return items.stream()
                .map(i -> new PromotionItemResponse(i.getTargetId(), i.getValue()))
                .collect(Collectors.toList());
    }

    /**
     * Builds an {@link ActivePromotionResponse} by embedding participating product summaries.
     * <ul>
     *   <li>PRODUCT scope – items are productIds → fetch summaries by product ID</li>
     *   <li>SKU scope     – items are skuIds    → fetch parent product summaries</li>
     *   <li>CATEGORY scope – items are categoryIds → fetch summaries by category</li>
     *   <li>STORE_WIDE    – no items; products list is empty (applies to everything)</li>
     * </ul>
     */
    private ActivePromotionResponse mapToActiveResponse(Promotion p) {
        ActivePromotionResponse resp = new ActivePromotionResponse();
        resp.setId(p.getId());
        resp.setName(p.getName());
        resp.setType(p.getType());
        resp.setDefaultValue(p.getDefaultValue());
        resp.setStartTime(p.getStartTime());
        resp.setEndTime(p.getEndTime());
        resp.setScope(p.getScope());

        List<String> targetIds = p.getItems() == null ? List.of()
                : p.getItems().stream()
                        .map(Promotion.PromotionItem::getTargetId)
                        .collect(Collectors.toList());

        List<ProductSummaryResponse> products;
        if (p.getScope() == null || p.getScope() == Promotion.Scope.STORE_WIDE || targetIds.isEmpty()) {
            products = new ArrayList<>();
        } else {
            products = switch (p.getScope()) {
                case PRODUCT  -> productService.getProductSummariesByIds(targetIds);
                case SKU      -> productService.getProductSummariesBySkuIds(targetIds);
                case CATEGORY -> productService.getProductSummariesByCategoryIds(targetIds);
                default       -> new ArrayList<>();
            };
        }
        resp.setProducts(products);
        return resp;
    }
}
