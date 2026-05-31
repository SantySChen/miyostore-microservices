package com.miyostore.productservice.service.impl;

import com.miyostore.common.exception.BusinessException;
import com.miyostore.common.exception.ResourceNotFoundException;
import com.miyostore.productservice.dto.ProductRequest;
import com.miyostore.productservice.dto.ProductResponse;
import com.miyostore.productservice.dto.ProductSearchResult;
import com.miyostore.productservice.dto.ProductSummaryResponse;
import com.miyostore.productservice.entity.Product;
import com.miyostore.productservice.repository.CategoryRepository;
import com.miyostore.productservice.repository.ProductRepository;
import com.miyostore.productservice.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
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

    @Override
    public ProductResponse createProduct(ProductRequest request) {
        if (productRepository.existsByNameAndActiveTrue(request.getName())) {
            throw new BusinessException("Product already exists: " + request.getName());
        }
        return mapToResponse(productRepository.save(mapToProduct(request)));
    }

    @Override
    public ProductResponse updateProduct(String id, ProductRequest request) {
        Product existing = getProductEntityById(id);
        Product updated = mapToProduct(request);
        updated.setId(existing.getId());
        updated.setCreatedAt(existing.getCreatedAt());
        return mapToResponse(productRepository.save(updated));
    }

    @Override
    public void deleteProduct(String id) {
        Product product = getProductEntityById(id);
        product.setActive(false);
        productRepository.save(product);
    }

    @Override
    public ProductResponse getProductById(String id) {
        return mapToResponse(getProductEntityById(id));
    }

    @Override
    public List<ProductResponse> getProducts(String categoryId) {
        List<Product> products = (categoryId != null)
                ? productRepository.findByCategoryIdAndActiveTrue(categoryId)
                : productRepository.findByActiveTrue();
        return products.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    public List<ProductSummaryResponse> searchProducts(String keyword) {
        if (keyword == null || keyword.isBlank()) return List.of();

        String trimmed = keyword.trim();

        // Query: active products matching keyword in name, tags, or description
        Query query = new Query(new Criteria().andOperator(
                Criteria.where("active").is(true),
                new Criteria().orOperator(
                        Criteria.where("name").regex(trimmed, "i"),
                        Criteria.where("tags").regex(trimmed, "i"),
                        Criteria.where("description").regex(trimmed, "i")
                )
        ));

        List<Product> results = mongoTemplate.find(query, Product.class);
        LocalDateTime now = LocalDateTime.now();

        // Rank by: name match (1000) > tags (500) > description (100) > active promotion (50) > total sold (max 49)
        return results.stream()
                .sorted(Comparator.comparingInt((Product p) -> -computeRankScore(p, trimmed, now)))
                .map(this::mapToSummary)
                .collect(Collectors.toList());
    }

    @Override
    public Page<ProductSummaryResponse> getProductsOnPromotion(Pageable pageable) {
        return productRepository.findProductsWithActivePromotion(LocalDateTime.now(), pageable)
                .map(this::mapToSummary);
    }

    @Override
    public Page<ProductSummaryResponse> getProductSummaries(String categoryId, Pageable pageable) {
        Page<Product> products = (categoryId != null)
                ? productRepository.findByCategoryIdAndActiveTrue(categoryId, pageable)
                : productRepository.findByActiveTrue(pageable);
        return products.map(this::mapToSummary);
    }

    @Override
    public Page<ProductSummaryResponse> getProductsByCategory(String categoryId, Pageable pageable) {
        Set<String> ids = collectDescendantIds(categoryId);
        return productRepository.findByCategoryIdInAndActiveTrue(ids, pageable).map(this::mapToSummary);
    }

    @Override
    public List<ProductResponse> getProductsByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        return productRepository.findAllById(ids).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<ProductSearchResult> autocomplete(String query, int limit) {
        if (query == null || query.isBlank()) return List.of();

        String trimmed = query.trim();
        Query mongoQuery = new Query(new Criteria().andOperator(
                Criteria.where("active").is(true),
                new Criteria().orOperator(
                        Criteria.where("name").regex(trimmed, "i"),
                        Criteria.where("tags").regex(trimmed, "i"),
                        Criteria.where("description").regex(trimmed, "i")
                )
        ));

        LocalDateTime now = LocalDateTime.now();
        return mongoTemplate.find(mongoQuery, Product.class)
                .stream()
                .sorted(Comparator.comparingInt((Product p) -> -computeRankScore(p, trimmed, now)))
                .limit(limit)
                .map(this::mapToSearchResult)
                .collect(Collectors.toList());
    }

    // ── Search ranking helpers ────────────────────────────────────────────────

    private int computeRankScore(Product p, String keyword, LocalDateTime now) {
        String kw = keyword.toLowerCase();
        int score = 0;

        // Name match — highest priority
        if (p.getName() != null && p.getName().toLowerCase().contains(kw)) score += 1000;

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
                .externalUrl(request.getExternalUrl())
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

    private ProductResponse mapToResponse(Product product) {
        ProductResponse response = new ProductResponse();
        response.setId(product.getId());
        response.setName(product.getName());
        response.setBrand(product.getBrand());
        response.setDescription(product.getDescription());
        response.setCategoryId(product.getCategoryId());
        response.setTags(product.getTags());
        response.setImages(product.getImages());
        response.setAttributeOptions(product.getAttributeOptions());
        response.setExternalUrl(product.getExternalUrl());
        response.setActive(product.getActive());
        response.setCreatedAt(product.getCreatedAt());
        response.setUpdatedAt(product.getUpdatedAt());
        response.setSkus(product.getSkus().stream()
                .map(this::mapToSkuResponse).collect(Collectors.toList()));
        return response;
    }

    private ProductSummaryResponse mapToSummary(Product product) {
        String productImage = (product.getImages() != null && !product.getImages().isEmpty())
                ? product.getImages().get(0) : null;

        List<ProductSummaryResponse.SkuSummary> skuSummaries = product.getSkus().stream()
                .map(sku -> {
                    ProductSummaryResponse.SkuSummary s = new ProductSummaryResponse.SkuSummary();
                    s.setSkuId(sku.getSkuId());
                    s.setAttributes(sku.getAttributes());
                    s.setPrice(sku.getPrice());
                    s.setSold(sku.getSold());
                    s.setPromotion(sku.getPromotion());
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

    private ProductResponse.SkuResponse mapToSkuResponse(Product.Sku sku) {
        ProductResponse.SkuResponse skuResponse = new ProductResponse.SkuResponse();
        skuResponse.setSkuId(sku.getSkuId());
        skuResponse.setAttributes(sku.getAttributes());
        skuResponse.setOriginalPrice(sku.getPrice());
        skuResponse.setSold(sku.getSold());
        skuResponse.setImageUrls(sku.getImageUrls());
        skuResponse.setPromotion(sku.getPromotion());

        LocalDateTime now = LocalDateTime.now();
        Product.Promotion promo = sku.getPromotion();

        if (promo != null && Boolean.TRUE.equals(promo.getAvailable())
                && promo.getStartTime() != null
                && promo.getEndTime() != null
                && now.isAfter(promo.getStartTime())
                && now.isBefore(promo.getEndTime())) {

            skuResponse.setOnPromotion(true);
            switch (promo.getType()) {
                case PERCENTAGE -> skuResponse.setEffectivePrice(
                        sku.getPrice().multiply(java.math.BigDecimal.ONE.subtract(
                                promo.getValue().divide(java.math.BigDecimal.valueOf(100),
                                        10, java.math.RoundingMode.HALF_UP))));
                case FIXED -> skuResponse.setEffectivePrice(sku.getPrice().subtract(promo.getValue()));
                case LIMITED_TIME -> skuResponse.setEffectivePrice(sku.getPrice()); // no discount, just timed
            }
            // All active promotions mean the item IS in stock (available during window)
            skuResponse.setInStock(true);

        } else {
            skuResponse.setOnPromotion(false);
            skuResponse.setEffectivePrice(sku.getPrice());
            skuResponse.setInStock(promo == null
                    || promo.getType() != Product.PromotionType.LIMITED_TIME
                    || promo.getEndTime() == null
                    || now.isBefore(promo.getEndTime()));
        }

        return skuResponse;
    }
}