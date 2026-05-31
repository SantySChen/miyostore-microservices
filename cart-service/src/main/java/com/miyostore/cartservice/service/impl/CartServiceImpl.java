package com.miyostore.cartservice.service.impl;

import com.miyostore.cartservice.client.ProductServiceClient;
import com.miyostore.cartservice.dto.AddCartItemRequest;
import com.miyostore.cartservice.dto.CartResponse;
import com.miyostore.cartservice.dto.UpdateCartItemRequest;
import com.miyostore.cartservice.entity.Cart;
import com.miyostore.cartservice.repository.CartRepository;
import com.miyostore.cartservice.service.CartService;
import com.miyostore.common.exception.BusinessException;
import com.miyostore.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Implementation of CartService.
 * Fetches real-time price and stock info from product-service via Feign.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final ProductServiceClient productServiceClient;
    private final MongoTemplate mongoTemplate;

    @Override
    public CartResponse getCart(Long userId) {
        Cart cart = getOrCreateCart(userId);
        return mapToResponse(cart);
    }

    @Override
    public CartResponse addItem(Long userId, AddCartItemRequest request) {
        // Validate outside retry — product-service call is not idempotent-safe to repeat
        ProductServiceClient.ProductResponse product = getProduct(request.getProductId());
        ProductServiceClient.SkuResponse sku = getSku(product, request.getSkuId());

        if (!sku.inStock()) {
            throw new BusinessException("This item is currently out of stock");
        }

        return withRetry(() -> {
            Cart cart = getOrCreateCart(userId);
            List<Cart.CartItem> items = cart.getItems();

            Optional<Cart.CartItem> existing = items.stream()
                    .filter(i -> i.getProductId().equals(request.getProductId())
                            && i.getSkuId().equals(request.getSkuId()))
                    .findFirst();

            if (existing.isPresent()) {
                existing.get().setQuantity(existing.get().getQuantity() + request.getQuantity());
            } else {
                Cart.CartItem newItem = Cart.CartItem.builder()
                        .productId(request.getProductId())
                        .skuId(request.getSkuId())
                        .productName(product.name())
                        .skuAttributes(sku.attributes())
                        .imageUrl(resolveImage(sku.imageUrls(), product.images()))
                        .externalUrl(product.externalUrl())
                        .quantity(request.getQuantity())
                        .build();
                items.add(newItem);
            }

            // Reuse the already-fetched product to skip a second product-service call
            return mapToResponse(cartRepository.save(cart), Map.of(product.id(), product));
        });
    }

    @Override
    public CartResponse updateItem(Long userId, String productId, String skuId,
                                   UpdateCartItemRequest request) {
        return withRetry(() -> {
            Cart cart = getOrCreateCart(userId);

            cart.getItems().stream()
                    .filter(i -> i.getProductId().equals(productId)
                            && i.getSkuId().equals(skuId))
                    .findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("Cart item", skuId))
                    .setQuantity(request.getQuantity());

            return mapToResponse(cartRepository.save(cart));
        });
    }

    @Override
    public CartResponse removeItem(Long userId, String productId, String skuId) {
        return withRetry(() -> {
            Cart cart = getOrCreateCart(userId);

            boolean removed = cart.getItems().removeIf(
                    i -> i.getProductId().equals(productId) && i.getSkuId().equals(skuId));

            if (!removed) {
                throw new ResourceNotFoundException("Cart item", skuId);
            }

            return mapToResponse(cartRepository.save(cart));
        });
    }

    @Override
    public void clearCart(Long userId) {
        withRetry(() -> {
            Cart cart = getOrCreateCart(userId);
            cart.setItems(new ArrayList<>());
            cartRepository.save(cart);
            return null;
        });
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    /**
     * Atomically finds the cart for the user, or creates one if it doesn't exist.
     * Uses MongoDB findAndModify with upsert=true to eliminate race conditions.
     * Also repairs any legacy documents missing the @Version field.
     */
    private Cart getOrCreateCart(Long userId) {
        Query query = Query.query(Criteria.where("userId").is(userId));
        Update update = new Update()
                .setOnInsert("userId", userId)
                .setOnInsert("items", new ArrayList<>())
                .setOnInsert("version", 0L);
        FindAndModifyOptions options = FindAndModifyOptions.options()
                .upsert(true)
                .returnNew(true);

        try {
            Cart cart = mongoTemplate.findAndModify(query, update, options, Cart.class);
            if (cart == null) {
                return cartRepository.findByUserId(userId)
                        .orElseThrow(() -> new BusinessException("Failed to initialize cart"));
            }

            // Repair legacy documents that are missing the version field.
            // Without version, Spring Data treats the entity as "new" and calls INSERT,
            // which causes E11000 duplicate key error on _id.
            if (cart.getVersion() == null) {
                log.warn("Cart {} missing version field — repairing", cart.getId());
                mongoTemplate.updateFirst(
                        Query.query(Criteria.where("_id").is(cart.getId())),
                        new Update().set("version", 0L),
                        Cart.class
                );
                cart.setVersion(0L);
            }

            return cart;
        } catch (DuplicateKeyException e) {
            // Extremely rare concurrent upsert — fetch the winner
            log.warn("Concurrent cart creation for userId {}, fetching existing", userId);
            return cartRepository.findByUserId(userId)
                    .orElseThrow(() -> new BusinessException("Failed to initialize cart"));
        }
    }

    private ProductServiceClient.ProductResponse getProduct(String productId) {
        try {
            var response = productServiceClient.getProductById(productId);
            if (response == null || response.getData() == null) {
                throw new ResourceNotFoundException("Product", productId);
            }
            return response.getData();
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to fetch product {}: {}", productId, e.getMessage());
            throw new BusinessException("Unable to fetch product information");
        }
    }

    private ProductServiceClient.SkuResponse getSku(
            ProductServiceClient.ProductResponse product, String skuId) {
        return product.skus().stream()
                .filter(s -> s.skuId().equals(skuId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("SKU", skuId));
    }

    private CartResponse mapToResponse(Cart cart) {
        return mapToResponse(cart, Map.of());
    }

    private CartResponse mapToResponse(Cart cart,
            Map<String, ProductServiceClient.ProductResponse> prefetched) {
        CartResponse response = new CartResponse();
        response.setCartId(cart.getId());
        response.setUserId(cart.getUserId());

        List<CartResponse.CartItemResponse> itemResponses = new ArrayList<>();
        BigDecimal totalPrice = BigDecimal.ZERO;
        int totalItems = 0;

        // Only fetch products not already in the prefetch cache
        List<String> productIds = cart.getItems().stream()
                .map(Cart.CartItem::getProductId)
                .distinct()
                .filter(id -> !prefetched.containsKey(id))
                .collect(Collectors.toList());

        Map<String, ProductServiceClient.ProductResponse> productMap = new HashMap<>(prefetched);
        productMap.putAll(fetchProductsBatch(productIds));

        for (Cart.CartItem item : cart.getItems()) {
            CartResponse.CartItemResponse itemResponse = new CartResponse.CartItemResponse();
            itemResponse.setProductId(item.getProductId());
            itemResponse.setSkuId(item.getSkuId());
            itemResponse.setProductName(item.getProductName());
            itemResponse.setSkuAttributes(item.getSkuAttributes());
            itemResponse.setImageUrl(item.getImageUrl());
            itemResponse.setExternalUrl(item.getExternalUrl());
            itemResponse.setQuantity(item.getQuantity());

            ProductServiceClient.ProductResponse product = productMap.get(item.getProductId());
            if (product != null) {
                itemResponse.setExternalUrl(product.externalUrl());
                try {
                    ProductServiceClient.SkuResponse sku = getSku(product, item.getSkuId());
                    itemResponse.setOriginalPrice(sku.originalPrice());
                    itemResponse.setEffectivePrice(sku.effectivePrice());
                    itemResponse.setOnPromotion(sku.onPromotion());
                    itemResponse.setInStock(sku.inStock());
                    // Real-time image: SKU image preferred, fall back to product main image
                    itemResponse.setImageUrl(resolveImage(sku.imageUrls(), product.images()));

                    BigDecimal subtotal = sku.effectivePrice()
                            .multiply(BigDecimal.valueOf(item.getQuantity()));
                    itemResponse.setSubtotal(subtotal);
                    totalPrice = totalPrice.add(subtotal);
                } catch (Exception e) {
                    log.warn("Cannot resolve SKU {} for product {}: {}",
                            item.getSkuId(), item.getProductId(), e.getMessage());
                    itemResponse.setInStock(false);
                }
            } else {
                // Product deleted or unavailable - keep item but mark as unavailable
                log.warn("Product {} not found in batch response", item.getProductId());
                itemResponse.setInStock(false);
            }

            totalItems += item.getQuantity();
            itemResponses.add(itemResponse);
        }

        response.setItems(itemResponses);
        response.setTotalPrice(totalPrice);
        response.setTotalItems(totalItems);

        return response;
    }

    private static final int MAX_RETRIES = 3;

    /** Returns the first SKU image if available, otherwise the first product-level image. */
    private String resolveImage(List<String> skuImages, List<String> productImages) {
        if (skuImages != null && !skuImages.isEmpty()) return skuImages.get(0);
        if (productImages != null && !productImages.isEmpty()) return productImages.get(0);
        return null;
    }

    private <T> T withRetry(Supplier<T> operation) {
        int attempts = 0;
        while (true) {
            try {
                return operation.get();
            } catch (OptimisticLockingFailureException e) {
                if (++attempts >= MAX_RETRIES) throw e;
                log.warn("Concurrent cart modification, retrying ({}/{})", attempts, MAX_RETRIES);
            }
        }
    }

    private Map<String, ProductServiceClient.ProductResponse> fetchProductsBatch(List<String> productIds) {
        if (productIds.isEmpty()) return Map.of();
        try {
            var apiResponse = productServiceClient.getProductsByIds(productIds);
            if (apiResponse == null || apiResponse.getData() == null) return Map.of();
            return apiResponse.getData().stream()
                    .collect(Collectors.toMap(ProductServiceClient.ProductResponse::id, p -> p));
        } catch (Exception e) {
            log.error("Batch product fetch failed: {}", e.getMessage());
            return Map.of();
        }
    }
}
