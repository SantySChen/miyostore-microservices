package com.miyomart.productservice.controller;

import com.miyomart.common.response.ApiResponse;
import com.miyomart.productservice.dto.CategoryRequest;
import com.miyomart.productservice.entity.Category;
import com.miyomart.productservice.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Category> createCategory(@Valid @RequestBody CategoryRequest request) {
        return ApiResponse.ok("Category created", categoryService.createCategory(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Category> updateCategory(@PathVariable String id,
                                                @Valid @RequestBody CategoryRequest request) {
        return ApiResponse.ok("Category updated", categoryService.updateCategory(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteCategory(@PathVariable String id) {
        categoryService.deleteCategory(id);
        return ApiResponse.ok("Category deleted", null);
    }
}