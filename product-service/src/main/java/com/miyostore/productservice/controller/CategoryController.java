package com.miyostore.productservice.controller;

import com.miyostore.common.response.ApiResponse;
import com.miyostore.productservice.dto.CategoryBatchRequest;
import com.miyostore.productservice.dto.CategoryRenameRequest;
import com.miyostore.productservice.dto.CategoryRequest;
import com.miyostore.productservice.dto.CategoryTreeNode;
import com.miyostore.productservice.entity.Category;
import com.miyostore.productservice.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Handles category CRUD endpoints.
 */
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public ApiResponse<List<Category>> getRootCategories() {
        return ApiResponse.ok(categoryService.getRootCategories());
    }

    @GetMapping("/tree")
    public ApiResponse<List<CategoryTreeNode>> getCategoryTree() {
        return ApiResponse.ok(categoryService.getCategoryTree());
    }

    @GetMapping("/{id}/children")
    public ApiResponse<List<Category>> getChildCategories(@PathVariable String id) {
        return ApiResponse.ok(categoryService.getChildCategories(id));
    }

    @GetMapping("/{id}")
    public ApiResponse<Category> getCategoryById(@PathVariable String id) {
        return ApiResponse.ok(categoryService.getCategoryById(id));
    }

    @GetMapping("/slug/{slug}")
    public ApiResponse<Category> getCategoryBySlug(@PathVariable String slug) {
        return ApiResponse.ok(categoryService.getCategoryBySlug(slug));
    }

    @PostMapping("/batch")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ApiResponse<Void> batchSave(@Valid @RequestBody CategoryBatchRequest request) {
        categoryService.batchSave(request);
        return ApiResponse.ok("Categories saved", null);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Category> createCategory(@Valid @RequestBody CategoryRequest request) {
        return ApiResponse.ok("Category created", categoryService.createCategory(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Category> updateCategory(@PathVariable String id,
                                                @Valid @RequestBody CategoryRequest request) {
        return ApiResponse.ok("Category updated", categoryService.updateCategory(id, request));
    }

    @PatchMapping("/{id}/name")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Category> renameCategory(@PathVariable String id,
                                                @Valid @RequestBody CategoryRenameRequest request) {
        return ApiResponse.ok("Category renamed", categoryService.renameCategory(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deleteCategory(@PathVariable String id) {
        categoryService.deleteCategory(id);
        return ApiResponse.ok("Category deleted", null);
    }
}