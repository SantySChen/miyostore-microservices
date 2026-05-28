package com.miyostore.productservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Request body for renaming a category.
 */
@Data
public class CategoryRenameRequest {

    @NotBlank(message = "Category name is required")
    private String name;
}

