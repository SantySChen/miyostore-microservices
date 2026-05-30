package com.miyostore.productservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Lightweight DTO for autocomplete / instant search dropdown.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSearchResult {

    private String id;
    private String name;
    private String image;       // first product image
    private List<String> tags;
    private String snippet;     // first 80 chars of description
    private BigDecimal minPrice; // lowest SKU price
}

