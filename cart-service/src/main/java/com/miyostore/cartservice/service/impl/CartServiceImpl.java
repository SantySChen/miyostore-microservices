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
import org.springframework.stereotype.Service;

import org.springframework.dao.OptimisticLockingFailureException;

import java.math.BigDecimal;
import java.util.ArrayList;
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
                        .imageUrl(sku.imageUrls() != null && !sku.imageUrls().isEmpty()
                                ? sku.imageUrls().get(0) : null)
                        .quantity(request.getQuantity())
                        .build();
                items.add(newItem);
            }

            return mapToResponse(cartRepository.save(cart));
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

    private Cart getOrCreateCart(Long userId) {
        return cartRepository.findByUserId(userId)
                .orElseGet(() -> cartRepository.save(
                        Cart.builder().userId(userId).build()));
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
        CartResponse response = new CartResponse();
        response.setCartId(cart.getId());
        response.setUserId(cart.getUserId());

        List<CartResponse.CartItemResponse> itemResponses = new ArrayList<>();
        BigDecimal totalPrice = BigDecimal.ZERO;
        int totalItems = 0;

        // Collect distinct product IDs and fetch all in one call
        List<String> productIds = cart.getItems().stream()
                .map(Cart.CartItem::getProductId)
                .distinct()
                .collect(Collectors.toList());

        Map<String, ProductServiceClient.ProductResponse> productMap = fetchProductsBatch(productIds);

        for (Cart.CartItem item : cart.getItems()) {
            CartResponse.CartItemResponse itemResponse = new CartResponse.CartItemResponse();
            itemResponse.setProductId(item.getProductId());
            itemResponse.setSkuId(item.getSkuId());
            itemResponse.setProductName(item.getProductName());
            itemResponse.setSkuAttributes(item.getSkuAttributes());
            itemResponse.setImageUrl(item.getImageUrl());
            itemResponse.setQuantity(item.getQuantity());

            ProductServiceClient.ProductResponse product = productMap.get(item.getProductId());
            if (product != null) {
                try {
                    ProductServiceClient.SkuResponse sku = getSku(product, item.getSkuId());
                    itemResponse.setOriginalPrice(sku.originalPrice());
                    itemResponse.setEffectivePrice(sku.effectivePrice());
                    itemResponse.setOnPromotion(sku.onPromotion());
                    itemResponse.setInStock(sku.inStock());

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
