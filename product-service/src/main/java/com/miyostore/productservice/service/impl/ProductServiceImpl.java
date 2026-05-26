package com.miyostore.productservice.service.impl;

import com.miyostore.common.exception.BusinessException;
import com.miyostore.common.exception.ResourceNotFoundException;
import com.miyostore.productservice.dto.ProductRequest;
import com.miyostore.productservice.dto.ProductResponse;
import com.miyostore.productservice.entity.Product;
import com.miyostore.productservice.repository.ProductRepository;
import com.miyostore.productservice.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implementation of ProductService.
 * Handles product CRUD and promotion logic.
 */
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    @Override
    public ProductResponse createProduct(ProductRequest request) {
        if (productRepository.existsByNameAndActiveTrue(request.getName())) {
            throw new BusinessException("Product already exists: " + request.getName());
        }

        Product product = mapToProduct(request);
        return mapToResponse(productRepository.save(product));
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
    public Page<ProductResponse> getProducts(String categoryId, Pageable pageable) {
        if (categoryId != null) {
            return productRepository
                    .findByCategoryIdAndActiveTrue(categoryId, pageable)
                    .map(this::mapToResponse);
        }
        return productRepository.findByActiveTrue(pageable).map(this::mapToResponse);
    }

    @Override
    public Page<ProductResponse> searchProducts(String keyword, Pageable pageable) {
        // Basic search by tag
        // TODO: upgrade to full-text search later
        return productRepository.findByActiveTrue(pageable).map(this::mapToResponse);
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private Product getProductEntityById(String id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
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

        return Product.builder()
                .name(request.getName())
                .brand(request.getBrand())
                .description(request.getDescription())
                .categoryId(request.getCategoryId())
                .tags(request.getTags())
                .images(request.getImages())
                .attributeKeys(request.getAttributeKeys())
                .externalUrl(request.getExternalUrl())
                .skus(skus)
                .hasActivePromotion(hasAnyActivePromotion(skus, LocalDateTime.now()))
                .build();
    }

    private Product.Promotion mapToPromotion(ProductRequest.PromotionRequest req) {
        if (req == null) return null;
        return Product.Promotion.builder()
                .type(Product.PromotionType.valueOf(req.getType()))
                .value(req.getValue())
                .startTime(req.getStartTime())
                .endTime(req.getEndTime())
                .available(req.getAvailable())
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
        response.setAttributeKeys(product.getAttributeKeys());
        response.setExternalUrl(product.getExternalUrl());
        response.setActive(product.getActive());
        response.setHasActivePromotion(Boolean.TRUE.equals(product.getHasActivePromotion()));
        response.setCreatedAt(product.getCreatedAt());
        response.setUpdatedAt(product.getUpdatedAt());

        List<ProductResponse.SkuResponse> skuResponses = product.getSkus().stream()
                .map(this::mapToSkuResponse)
                .collect(Collectors.toList());
        response.setSkus(skuResponses);

        return response;
    }

    private boolean hasAnyActivePromotion(List<Product.Sku> skus, LocalDateTime now) {
        return skus != null && skus.stream().anyMatch(sku -> isPromotionActive(sku.getPromotion(), now));
    }

    private boolean isPromotionActive(Product.Promotion promo, LocalDateTime now) {
        return promo != null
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

        // Calculate effective price and stock status
        LocalDateTime now = LocalDateTime.now();
        Product.Promotion promo = sku.getPromotion();

        if (promo != null && promo.getAvailable()
                && now.isAfter(promo.getStartTime())
                && now.isBefore(promo.getEndTime())) {

            skuResponse.setOnPromotion(true);

            switch (promo.getType()) {
                case PERCENTAGE ->
                        skuResponse.setEffectivePrice(
                                sku.getPrice().multiply(
                                        java.math.BigDecimal.ONE.subtract(
                                                promo.getValue().divide(java.math.BigDecimal.valueOf(100)))));
                case FIXED ->
                        skuResponse.setEffectivePrice(sku.getPrice().subtract(promo.getValue()));
                case LIMITED_TIME ->
                        skuResponse.setEffectivePrice(sku.getPrice());
            }

            // LIMITED_TIME expired = out of stock
            skuResponse.setInStock(promo.getType() != Product.PromotionType.LIMITED_TIME);

        } else {
            skuResponse.setOnPromotion(false);
            skuResponse.setEffectivePrice(sku.getPrice());

            // LIMITED_TIME expired = out of stock
            if (promo != null && promo.getType() == Product.PromotionType.LIMITED_TIME
                    && now.isAfter(promo.getEndTime())) {
                skuResponse.setInStock(false);
            } else {
                skuResponse.setInStock(true);
            }
        }

        return skuResponse;
    }
}