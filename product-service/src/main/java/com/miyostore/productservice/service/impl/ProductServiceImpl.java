package com.miyostore.productservice.service.impl;

import com.miyostore.common.exception.BusinessException;
import com.miyostore.common.exception.ResourceNotFoundException;
import com.miyostore.productservice.dto.ProductRequest;
import com.miyostore.productservice.dto.ProductResponse;
import com.miyostore.productservice.dto.ProductSearchResult;
import com.miyostore.productservice.dto.ProductSummaryResponse;
import com.miyostore.productservice.dto.UpdateSkuSoldRequest;
import com.miyostore.productservice.entity.Product;
import com.miyostore.productservice.entity.Promotion;
import com.miyostore.productservice.repository.CategoryRepository;
import com.miyostore.productservice.repository.ProductRepository;
import com.miyostore.productservice.repository.PromotionRepository;
import com.miyostore.productservice.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final MongoTemplate mongoTemplate;
    private final PromotionRepository promotionRepository;
    private final com.miyostore.productservice.service.R2Service r2Service;

    @Override
    public ProductResponse createProduct(ProductRequest request) {
        if (productRepository.existsByNameAndActiveTrue(request.getName())) {
            throw new BusinessException("Product already exists: " + request.getName());
        }
        List<Promotion> campaigns = promotionRepository.findAllCurrentlyActive(LocalDateTime.now());
        return mapToResponse(productRepository.save(mapToProduct(request)), campaigns);
    }

    @Override
    public ProductResponse updateProduct(String id, ProductRequest request) {
        Product existing = getProductEntityById(id);
        Product updated = mapToProduct(request);
        updated.setId(existing.getId());
        updated.setCreatedAt(existing.getCreatedAt());

        // Delete R2 images that were removed in this update
        deleteRemovedImages(existing, updated);

        List<Promotion> campaigns = promotionRepository.findAllCurrentlyActive(LocalDateTime.now());
        return mapToResponse(productRepository.save(updated), campaigns);
    }

    @Override
    public void deleteProduct(String id) {
        Product product = getProductEntityById(id);
        deleteAllProductImages(product);
        productRepository.delete(product);
    }

    @Override
    public ProductResponse getProductById(String id) {
        List<Promotion> campaigns = promotionRepository.findAllCurrentlyActive(LocalDateTime.now());
        return mapToResponse(getProductEntityById(id), campaigns);
    }

    @Override
    public List<ProductResponse> getProducts(String categoryId) {
        List<Promotion> campaigns = promotionRepository.findAllCurrentlyActive(LocalDateTime.now());
        List<Product> products = (categoryId != null)
                ? productRepository.findByCategoryId(categoryId)
                : productRepository.findAll();
        return products.stream().map(p -> mapToResponse(p, campaigns)).collect(Collectors.toList());
    }

    @Override
    public List<ProductSummaryResponse> searchProducts(String keyword) {
        if (keyword == null || keyword.isBlank()) return List.of();

        String trimmed = keyword.trim();
        Query query = new Query(
                new Criteria().orOperator(
                        Criteria.where("name").regex(trimmed, "i"),
                        Criteria.where("brand").regex(trimmed, "i"),
                        Criteria.where("tags").regex(trimmed, "i"),
                        Criteria.where("description").regex(trimmed, "i")
                )
        );

        List<Product> results = mongoTemplate.find(query, Product.class);
        LocalDateTime now = LocalDateTime.now();
        List<Promotion> campaigns = promotionRepository.findAllCurrentlyActive(now);

        return results.stream()
                .sorted(Comparator.comparingInt((Product p) -> -computeRankScore(p, trimmed, now)))
                .map(p -> mapToSummary(p, campaigns))
                .collect(Collectors.toList());
    }

    @Override
    public Page<ProductSummaryResponse> getProductsOnPromotion(Pageable pageable) {
        List<Promotion> campaigns = promotionRepository.findAllCurrentlyActive(LocalDateTime.now());
        return productRepository.findProductsWithActivePromotion(LocalDateTime.now(), pageable)
                .map(p -> mapToSummary(p, campaigns));
    }

    @Override
    public Page<ProductSummaryResponse> getProductSummaries(String categoryId, Pageable pageable) {
        List<Promotion> campaigns = promotionRepository.findAllCurrentlyActive(LocalDateTime.now());
        // Default sort: updatedAt DESC (newest first); caller-supplied sort takes precedence
        Pageable sorted = pageable.getSort().isSorted()
                ? pageable
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                        Sort.by(Sort.Direction.DESC, "updatedAt"));
        Page<Product> products = (categoryId != null)
                ? productRepository.findByCategoryId(categoryId, sorted)
                : productRepository.findAll(sorted);
        return products.map(p -> mapToSummary(p, campaigns));
    }

    @Override
    public Page<ProductSummaryResponse> getProductsByCategory(String categoryId, Pageable pageable) {
        List<Promotion> campaigns = promotionRepository.findAllCurrentlyActive(LocalDateTime.now());
        Set<String> ids = collectDescendantIds(categoryId);
        return productRepository.findByCategoryIdIn(ids, pageable)
                .map(p -> mapToSummary(p, campaigns));
    }

    @Override
    public List<ProductResponse> getProductsByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        List<Promotion> campaigns = promotionRepository.findAllCurrentlyActive(LocalDateTime.now());
        return productRepository.findAllById(ids).stream()
                .map(p -> mapToResponse(p, campaigns))
                .collect(Collectors.toList());
    }

    @Override
    public List<ProductSummaryResponse> getProductSummariesByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        List<Promotion> campaigns = promotionRepository.findAllCurrentlyActive(LocalDateTime.now());
        return productRepository.findAllById(ids).stream()
                .map(p -> mapToSummary(p, campaigns))
                .collect(Collectors.toList());
    }

    @Override
    public List<ProductSummaryResponse> getProductSummariesBySkuIds(List<String> skuIds) {
        if (skuIds == null || skuIds.isEmpty()) return List.of();
        List<Promotion> campaigns = promotionRepository.findAllCurrentlyActive(LocalDateTime.now());
        return productRepository.findBySkusSkuIdIn(skuIds).stream()
                .map(p -> mapToSummary(p, campaigns))
                .collect(Collectors.toList());
    }

    @Override
    public List<ProductSummaryResponse> getProductSummariesByCategoryIds(List<String> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) return List.of();
        List<Promotion> campaigns = promotionRepository.findAllCurrentlyActive(LocalDateTime.now());
        return productRepository.findByCategoryIdIn(categoryIds).stream()
                .map(p -> mapToSummary(p, campaigns))
                .collect(Collectors.toList());
    }

    @Override
    public List<ProductSearchResult> autocomplete(String query, int limit) {
        if (query == null || query.isBlank()) return List.of();

        String trimmed = query.trim();
        Query mongoQuery = new Query(
                new Criteria().orOperator(
                        Criteria.where("name").regex(trimmed, "i"),
                        Criteria.where("brand").regex(trimmed, "i"),
                        Criteria.where("tags").regex(trimmed, "i"),
                        Criteria.where("description").regex(trimmed, "i")
                )
        );

        LocalDateTime now = LocalDateTime.now();
        return mongoTemplate.find(mongoQuery, Product.class)
                .stream()
                .sorted(Comparator.comparingInt((Product p) -> -computeRankScore(p, trimmed, now)))
                .limit(limit)
                .map(this::mapToSearchResult)
                .collect(Collectors.toList());
    }

    @Override
    public List<ProductSummaryResponse> getTopSelling(int limit) {
        // Aggregation: sum all skus.sold per product, sort desc, take top N
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.addFields()
                        .addFieldWithValue("totalSold",
                                new org.bson.Document("$sum", "$skus.sold"))
                        .build(),
                Aggregation.sort(Sort.by(Sort.Direction.DESC, "totalSold")),
                Aggregation.limit(limit)
        );
        AggregationResults<Product> results =
                mongoTemplate.aggregate(agg, "products", Product.class);
        List<Promotion> campaigns = promotionRepository.findAllCurrentlyActive(LocalDateTime.now());
        return results.getMappedResults().stream()
                .map(p -> mapToSummary(p, campaigns))
                .collect(Collectors.toList());
    }

    @Override
    public List<ProductSummaryResponse> getNewest(int limit) {
        Query query = new Query()
                .with(Sort.by(Sort.Direction.DESC, "createdAt"))
                .limit(limit);
        List<Promotion> campaigns = promotionRepository.findAllCurrentlyActive(LocalDateTime.now());
        return mongoTemplate.find(query, Product.class).stream()
                .map(p -> mapToSummary(p, campaigns))
                .collect(Collectors.toList());
    }

    @Override
    public void updateSkuSold(UpdateSkuSoldRequest request) {
        if (request.getItems() == null || request.getItems().isEmpty()) return;

        for (UpdateSkuSoldRequest.Item item : request.getItems()) {
            org.springframework.data.mongodb.core.query.Query query =
                    new org.springframework.data.mongodb.core.query.Query(
                            org.springframework.data.mongodb.core.query.Criteria
                                    .where("_id").is(item.getProductId())
                                    .and("skus.skuId").is(item.getSkuId())
                    );
            org.springframework.data.mongodb.core.query.Update update =
                    new org.springframework.data.mongodb.core.query.Update()
                            .inc("skus.$.sold", item.getQuantity());
            mongoTemplate.updateFirst(query, update, "products");
        }
    }

    // ── Search ranking helpers ────────────────────────────────────────────────

    private int computeRankScore(Product p, String keyword, LocalDateTime now) {
        String kw = keyword.toLowerCase();
        int score = 0;

        // Name match — highest priority
        if (p.getName() != null && p.getName().toLowerCase().contains(kw)) score += 1000;

        // Brand match
        if (p.getBrand() != null && p.getBrand().toLowerCase().contains(kw)) score += 700;

        // Tags match
        if (p.getTags() != null && p.getTags().stream().anyMatch(t -> t.toLowerCase().contains(kw))) score += 500;

        // Description match
        if (p.getDescription() != null && p.getDescription().toLowerCase().contains(kw)) score += 100;

        // Active promotion bonus
        if (p.getSkus() != null && p.getSkus().stream().anyMatch(sku -> isPromotionActive(sku.getPromotion(), now))) score += 50;

        // Total sold bonus (capped at 49 so it never overrides promotion)
        int totalSold = getTotalSold(p);
        score += Math.min(totalSold, 49);

        return score;
    }

    private int getTotalSold(Product p) {
        if (p.getSkus() == null) return 0;
        return p.getSkus().stream()
                .mapToInt(sku -> sku.getSold() != null ? sku.getSold() : 0)
                .sum();
    }

    // ── Scheduled tasks ────────────────────────────────────────────────────────

    /** Every 10 minutes: deactivate products with expired LIMITED_TIME promotions. */
    @Scheduled(fixedDelay = 10 * 60 * 1000)
    public void deactivateExpiredLimitedTimeProducts() {
        List<Product> expired = productRepository.findExpiredLimitedTimeProducts(LocalDateTime.now());
        if (expired.isEmpty()) return;
        expired.forEach(p -> p.setActive(false));
        productRepository.saveAll(expired);
        log.info("Deactivated {} product(s) with expired LIMITED_TIME promotion", expired.size());
    }

    // ── R2 image cleanup helpers ──────────────────────────────────────────────

    /**
     * Deletes from R2 any images that existed in {@code existing} but are absent in {@code updated}.
     * Covers both product-level images and per-SKU imageUrls.
     */
    private void deleteRemovedImages(Product existing, Product updated) {
        Set<String> newUrls = collectAllImageUrls(updated);

        collectAllImageUrls(existing).stream()
                .filter(url -> !newUrls.contains(url))
                .forEach(url -> {
                    try {
                        r2Service.deleteByPublicUrl(url);
                    } catch (Exception e) {
                        log.warn("Failed to delete removed R2 image, skipping (url={}): {}", url, e.getMessage());
                    }
                });
    }

    /** Deletes every R2 image belonging to the product (product images + all SKU images). */
    private void deleteAllProductImages(Product product) {
        collectAllImageUrls(product).forEach(url -> {
            try {
                r2Service.deleteByPublicUrl(url);
            } catch (Exception e) {
                log.warn("Failed to delete R2 image, skipping (url={}): {}", url, e.getMessage());
            }
        });
    }

    /** Collects all image URLs from a product: main images + all SKU imageUrls. */
    private Set<String> collectAllImageUrls(Product product) {
        Set<String> urls = new HashSet<>();
        if (product.getImages() != null) urls.addAll(product.getImages());
        if (product.getSkus() != null) {
            product.getSkus().forEach(sku -> {
                if (sku.getImageUrls() != null) urls.addAll(sku.getImageUrls());
            });
        }
        return urls;
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private Product getProductEntityById(String id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    private Set<String> collectDescendantIds(String categoryId) {
        Set<String> ids = new HashSet<>();
        ids.add(categoryId);
        categoryRepository.findByParentId(categoryId)
                .forEach(child -> ids.addAll(collectDescendantIds(child.getId())));
        return ids;
    }

    private Product mapToProduct(ProductRequest request) {
        List<Product.Sku> skus = request.getSkus().stream()
                .map(skuReq -> Product.Sku.builder()
                        .skuId(UUID.randomUUID().toString())
                        .attributes(skuReq.getAttributes())
                        .price(skuReq.getPrice())
                        .imageUrls(skuReq.getImageUrls())
                        .promotion(mapToPromotion(skuReq.getPromotion()))
                        .active(skuReq.getActive() != null ? skuReq.getActive() : true)
                        .build())
                .collect(Collectors.toList());

        // Use provided attributeOptions; if absent, auto-derive from SKU attributes
        Map<String, List<String>> attributeOptions = request.getAttributeOptions();
        if (attributeOptions == null || attributeOptions.isEmpty()) {
            attributeOptions = deriveAttributeOptions(skus);
        }

        return Product.builder()
                .name(request.getName())
                .brand(request.getBrand())
                .description(request.getDescription())
                .categoryId(request.getCategoryId())
                .tags(request.getTags())
                .images(request.getImages())
                .attributeOptions(attributeOptions)
                .externalUrls(request.getExternalUrls())
                .active(request.getActive() != null ? request.getActive() : true)
                .skus(skus)
                .build();
    }

    /**
     * Derives attributeOptions from SKU attributes.
     * e.g. SKUs: [{"颜色":"红色","尺寸":"S"}, {"颜色":"蓝色","尺寸":"M"}]
     *   →  {"颜色": ["红色","蓝色"], "尺寸": ["S","M"]}
     */
    private Map<String, List<String>> deriveAttributeOptions(List<Product.Sku> skus) {
        Map<String, LinkedHashSet<String>> optionsSet = new LinkedHashMap<>();
        for (Product.Sku sku : skus) {
            if (sku.getAttributes() == null) continue;
            sku.getAttributes().forEach((key, value) ->
                    optionsSet.computeIfAbsent(key, k -> new LinkedHashSet<>()).add(value));
        }
        Map<String, List<String>> result = new LinkedHashMap<>();
        optionsSet.forEach((key, values) -> result.put(key, new ArrayList<>(values)));
        return result;
    }

    private Product.Promotion mapToPromotion(ProductRequest.PromotionRequest req) {
        if (req == null || req.getType() == null) return null;
        Product.PromotionType type;
        try {
            type = Product.PromotionType.valueOf(req.getType().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Invalid promotion type: " + req.getType()
                    + ". Allowed: PERCENTAGE, FIXED, LIMITED_TIME");
        }
        return Product.Promotion.builder()
                .type(type)
                .value(req.getValue())
                .startTime(req.getStartTime())
                .endTime(req.getEndTime())
                .available(req.getAvailable() != null ? req.getAvailable() : true)
                .build();
    }

    private ProductResponse mapToResponse(Product product, List<Promotion> campaigns) {
        ProductResponse response = new ProductResponse();
        response.setId(product.getId());
        response.setName(product.getName());
        response.setBrand(product.getBrand());
        response.setDescription(product.getDescription());
        response.setCategoryId(product.getCategoryId());
        response.setTags(product.getTags());
        response.setImages(product.getImages());
        response.setAttributeOptions(product.getAttributeOptions());
        response.setExternalUrls(product.getExternalUrls());
        response.setActive(product.getActive());
        response.setCreatedAt(product.getCreatedAt());
        response.setUpdatedAt(product.getUpdatedAt());
        response.setSkus(product.getSkus().stream()
                .map(sku -> mapToSkuResponse(sku, product.getId(), product.getCategoryId(), campaigns))
                .collect(Collectors.toList()));
        return response;
    }

    private ProductSummaryResponse mapToSummary(Product product, List<Promotion> campaigns) {
        String productImage = (product.getImages() != null && !product.getImages().isEmpty())
                ? product.getImages().get(0) : null;

        List<ProductSummaryResponse.SkuSummary> skuSummaries = product.getSkus().stream()
                .map(sku -> {
                    ProductSummaryResponse.SkuSummary s = new ProductSummaryResponse.SkuSummary();
                    s.setSkuId(sku.getSkuId());
                    s.setAttributes(sku.getAttributes());
                    s.setPrice(sku.getPrice());
                    s.setSold(sku.getSold());
                    s.setActive(sku.getActive() != null ? sku.getActive() : true);
                    // Campaign promotion overrides SKU-level promotion
                    Optional<Promotion> campaign = findApplicableCampaign(
                            sku.getSkuId(), product.getId(), product.getCategoryId(), campaigns);
                    s.setPromotion(campaign.map(c -> toCampaignPromotion(c, product.getId())).orElse(sku.getPromotion()));
                    String skuImage = (sku.getImageUrls() != null && !sku.getImageUrls().isEmpty())
                            ? sku.getImageUrls().get(0) : productImage;
                    s.setImage(skuImage);
                    return s;
                })
                .collect(Collectors.toList());

        ProductSummaryResponse response = new ProductSummaryResponse();
        response.setId(product.getId());
        response.setName(product.getName());
        response.setBrand(product.getBrand());
        response.setImage(productImage);
        response.setAttributeOptions(product.getAttributeOptions());
        response.setExternalUrls(product.getExternalUrls());
        response.setSkus(skuSummaries);
        return response;
    }

    private ProductSearchResult mapToSearchResult(Product product) {
        String image = (product.getImages() != null && !product.getImages().isEmpty())
                ? product.getImages().get(0) : null;

        String snippet = null;
        if (product.getDescription() != null) {
            snippet = product.getDescription().length() > 80
                    ? product.getDescription().substring(0, 80) + "…"
                    : product.getDescription();
        }

        return ProductSearchResult.builder()
                .id(product.getId())
                .name(product.getName())
                .image(image)
                .tags(product.getTags())
                .snippet(snippet)
                .build();
    }

    private boolean isPromotionActive(Product.Promotion promo, LocalDateTime now) {        return promo != null
                && Boolean.TRUE.equals(promo.getAvailable())
                && promo.getStartTime() != null
                && promo.getEndTime() != null
                && now.isAfter(promo.getStartTime())
                && now.isBefore(promo.getEndTime());
    }

    private ProductResponse.SkuResponse mapToSkuResponse(Product.Sku sku,
                                                          String productId,
                                                          String categoryId,
                                                          List<Promotion> campaigns) {
        ProductResponse.SkuResponse skuResponse = new ProductResponse.SkuResponse();
        skuResponse.setSkuId(sku.getSkuId());
        skuResponse.setAttributes(sku.getAttributes());
        skuResponse.setOriginalPrice(sku.getPrice());
        skuResponse.setSold(sku.getSold());
        skuResponse.setImageUrls(sku.getImageUrls());
        skuResponse.setActive(sku.getActive() != null ? sku.getActive() : true);

        // Campaign promotion takes priority over per-SKU promotion
        Optional<Promotion> campaign = findApplicableCampaign(sku.getSkuId(), productId, categoryId, campaigns);
        Product.Promotion effectivePromo = campaign
                .map(c -> toCampaignPromotion(c, productId))
                .orElse(sku.getPromotion());

        skuResponse.setPromotion(effectivePromo);

        LocalDateTime now = LocalDateTime.now();

        if (effectivePromo != null && Boolean.TRUE.equals(effectivePromo.getAvailable())
                && effectivePromo.getStartTime() != null
                && effectivePromo.getEndTime() != null
                && now.isAfter(effectivePromo.getStartTime())
                && now.isBefore(effectivePromo.getEndTime())) {

            skuResponse.setOnPromotion(true);
            switch (effectivePromo.getType()) {
                case PERCENTAGE -> skuResponse.setEffectivePrice(
                        sku.getPrice().multiply(java.math.BigDecimal.ONE.subtract(
                                effectivePromo.getValue().divide(java.math.BigDecimal.valueOf(100),
                                        10, java.math.RoundingMode.HALF_UP))));
                case FIXED -> skuResponse.setEffectivePrice(sku.getPrice().subtract(effectivePromo.getValue()));
                case LIMITED_TIME -> skuResponse.setEffectivePrice(sku.getPrice());
            }
            skuResponse.setInStock(true);

        } else {
            skuResponse.setOnPromotion(false);
            skuResponse.setEffectivePrice(sku.getPrice());
            skuResponse.setInStock(effectivePromo == null
                    || effectivePromo.getType() != Product.PromotionType.LIMITED_TIME
                    || effectivePromo.getEndTime() == null
                    || now.isBefore(effectivePromo.getEndTime()));
        }

        return skuResponse;
    }

    /**
     * Finds the most specific active campaign for a SKU.
     * Priority: SKU(0) > PRODUCT(1) > CATEGORY(2) > STORE_WIDE(3)
     */
    private Optional<Promotion> findApplicableCampaign(String skuId, String productId,
                                                        String categoryId, List<Promotion> campaigns) {
        return campaigns.stream()
                .filter(p -> campaignAppliesToSku(p, skuId, productId, categoryId))
                .min(Comparator.comparingInt(p -> p.getScope().priority));
    }

    private boolean campaignAppliesToSku(Promotion p, String skuId, String productId, String categoryId) {
        return switch (p.getScope()) {
            case STORE_WIDE -> true;
            case CATEGORY   -> p.getItems() != null && p.getItems().stream()
                    .anyMatch(i -> categoryId != null && categoryId.equals(i.getTargetId()));
            case PRODUCT    -> p.getItems() != null && p.getItems().stream()
                    .anyMatch(i -> productId != null && productId.equals(i.getTargetId()));
            case SKU        -> p.getItems() != null && p.getItems().stream()
                    .anyMatch(i -> skuId != null && skuId.equals(i.getTargetId()));
        };
    }

    /** Converts a campaign Promotion into the existing Product.Promotion type for response fields. */
    private Product.Promotion toCampaignPromotion(Promotion campaign) {
        return toCampaignPromotion(campaign, null);
    }

    /**
     * Converts a campaign Promotion into Product.Promotion, using per-item override value when available.
     * @param targetId  productId or skuId to look up item-level discount override
     */
    private Product.Promotion toCampaignPromotion(Promotion campaign, String targetId) {
        java.math.BigDecimal value = campaign.getDefaultValue();
        if (targetId != null && campaign.getItems() != null) {
            value = campaign.getItems().stream()
                    .filter(i -> targetId.equals(i.getTargetId()) && i.getValue() != null)
                    .map(Promotion.PromotionItem::getValue)
                    .findFirst()
                    .orElse(value);
        }
        return Product.Promotion.builder()
                .type(Product.PromotionType.valueOf(campaign.getType().name()))
                .value(value)
                .startTime(campaign.getStartTime())
                .endTime(campaign.getEndTime())
                .available(campaign.getActive())
                .build();
    }
}