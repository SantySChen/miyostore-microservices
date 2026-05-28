package com.miyostore.productservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Request body for creating or updating a category.
 */
@Data
public class CategoryRequest {

    @NotBlank(message = "Category name is required")
    private String name;

    // Optional: if omitted, slug will be auto-generated from name
    private String slug;

    // null means top-level category
    private String parentId;

    @NotNull(message = "Level is required")
    private Integer level;
}
