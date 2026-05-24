package com.miyomart.productservice.service;

import com.miyomart.productservice.dto.CategoryRequest;
import com.miyomart.productservice.entity.Category;

import java.util.List;

/**
 * Handles category management operations.
 */
public interface CategoryService {

    Category createCategory(CategoryRequest request);

    Category updateCategory(String id, CategoryRequest request);

    void deleteCategory(String id);

    Category getCategoryById(String id);

    Category getCategoryBySlug(String slug);

    // Get top-level categories
    List<Category> getRootCategories();

    // Get children of a category
    List<Category> getChildCategories(String parentId);
}
