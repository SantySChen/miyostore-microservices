package com.miyostore.cartservice.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Cart entity stored in MongoDB.
 * One cart per user, persists permanently.
 * Items are cleared after order is placed, but cart document remains.
 */
@Document(collection = "carts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cart {

    @Id
    private String id;

    @Version
    private Long version;

    @Indexed(unique = true)
    private Long userId;

    @Builder.Default
    private List<CartItem> items = new ArrayList<>();

    @LastModifiedDate
    private LocalDateTime updatedAt;

    /**
     * Represents a single product variant in the cart.
     * Price is NOT stored here - fetched in real-time from product-service.
     */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CartItem {

        private String productId;
        private String skuId;

        // Snapshots - these don't change often
        private String productName;
        private Map<String, String> skuAttributes;
        private String imageUrl;
        private List<String> externalUrls;

        private Integer quantity;
    }
}