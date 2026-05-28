package com.miyostore.productservice.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Nested tree representation of a category, used by GET /api/categories/tree.
 */
@Data
@Builder
public class CategoryTreeNode {

    private String id;
    private String name;
    private String slug;
    private String parentId;
    private Integer level;
    private List<CategoryTreeNode> children;
}

