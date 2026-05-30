package com.miyostore.productservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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
    private String image;
    private List<String> tags;
    private String snippet;  // first 80 chars of description
}

