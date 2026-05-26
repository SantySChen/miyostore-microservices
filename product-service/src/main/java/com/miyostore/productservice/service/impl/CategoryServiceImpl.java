package com.miyostore.productservice.service.impl;

import com.miyostore.common.exception.BusinessException;
import com.miyostore.common.exception.ResourceNotFoundException;
import com.miyostore.productservice.dto.CategoryRequest;
import com.miyostore.productservice.entity.Category;
import com.miyostore.productservice.repository.CategoryRepository;
import com.miyostore.productservice.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Implementation of CategoryService.
 */
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;

    @Override
    public Category createCategory(CategoryRequest request) {
        if (categoryRepository.existsBySlug(request.getSlug())) {
            throw new BusinessException("Slug already exists: " + request.getSlug());
        }

        Category category = Category.builder()
                .name(request.getName())
                .slug(request.getSlug())
                .parentId(request.getParentId())
                .level(request.getLevel())
                .build();

        return categoryRepository.save(category);
    }

    @Override
    public Category updateCategory(String id, CategoryRequest request) {
        Category existing = getCategoryById(id);

        // Check slug conflict with other categories
        if (!existing.getSlug().equals(request.getSlug())
                && categoryRepository.existsBySlug(request.getSlug())) {
            throw new BusinessException("Slug already exists: " + request.getSlug());
        }

        existing.setName(request.getName());
        existing.setSlug(request.getSlug());
        existing.setParentId(request.getParentId());
        existing.setLevel(request.getLevel());

        return categoryRepository.save(existing);
    }

    @Override
    public void deleteCategory(String id) {
        Category category = getCategoryById(id);
        category.setActive(false);
        categoryRepository.save(category);
    }

    @Override
    public Category getCategoryById(String id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }

    @Override
    public Category getCategoryBySlug(String slug) {
        return categoryRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Category slug", slug));
    }

    @Override
    public List<Category> getRootCategories() {
        return categoryRepository.findByLevelAndActiveTrue(1);
    }

    @Override
    public List<Category> getChildCategories(String parentId) {
        return categoryRepository.findByParentIdAndActiveTrue(parentId);
    }
}
