package com.miyostore.productservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Request body for internal SKU sold count update.
 * Called by order-service when an order is completed.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateSkuSoldRequest {

    private List<Item> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Item {
        private String productId;
        private String skuId;
        private Integer quantity;
    }
}

