package com.miyostore.productservice.service;

import com.miyostore.productservice.dto.CategoryBatchRequest;
import com.miyostore.productservice.dto.CategoryRenameRequest;
import com.miyostore.productservice.dto.CategoryRequest;
import com.miyostore.productservice.dto.CategoryTreeNode;
import com.miyostore.productservice.entity.Category;

import java.util.List;

/**
 * Handles category management operations.
 */
public interface CategoryService {

    Category createCategory(CategoryRequest request);

    Category updateCategory(String id, CategoryRequest request);

    // Rename only: updates name and regenerates slug
    Category renameCategory(String id, CategoryRenameRequest request);

    // Soft-deletes the category and all its descendants recursively
    void deleteCategory(String id);

    Category getCategoryById(String id);

    Category getCategoryBySlug(String slug);

    // Get top-level categories
    List<Category> getRootCategories();

    // Get children of a category
    List<Category> getChildCategories(String parentId);

    // Get full nested category tree
    List<CategoryTreeNode> getCategoryTree();

    // Batch save: process CREATE / RENAME / DELETE operations in order
    void batchSave(CategoryBatchRequest request);
}
