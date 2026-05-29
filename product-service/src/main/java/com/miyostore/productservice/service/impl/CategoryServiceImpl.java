package com.miyostore.productservice.service.impl;

import com.miyostore.common.exception.BusinessException;
import com.miyostore.common.exception.ResourceNotFoundException;
import com.miyostore.productservice.dto.CategoryBatchRequest;
import com.miyostore.productservice.dto.CategoryRenameRequest;
import com.miyostore.productservice.dto.CategoryRequest;
import com.miyostore.productservice.dto.CategoryTreeNode;
import com.miyostore.productservice.entity.Category;
import com.miyostore.productservice.repository.CategoryRepository;
import com.miyostore.productservice.service.CategoryService;
import com.miyostore.productservice.service.SlugGeneratorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Implementation of CategoryService.
 */
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final SlugGeneratorService slugGeneratorService;

    @Override
    public Category createCategory(CategoryRequest request) {
        String baseSlug = (request.getSlug() != null && !request.getSlug().isBlank())
                ? request.getSlug()
                : slugGeneratorService.generateSlug(request.getName());

        String slug = ensureUniqueSlug(baseSlug, null);

        Category category = Category.builder()
                .name(request.getName())
                .slug(slug)
                .parentId(request.getParentId())
                .level(request.getLevel())
                .build();

        return categoryRepository.save(category);
    }

    @Override
    public Category updateCategory(String id, CategoryRequest request) {
        Category existing = getCategoryById(id);

        String baseSlug = (request.getSlug() != null && !request.getSlug().isBlank())
                ? request.getSlug()
                : slugGeneratorService.generateSlug(request.getName());

        String slug = ensureUniqueSlug(baseSlug, existing.getSlug());

        existing.setName(request.getName());
        existing.setSlug(slug);
        existing.setParentId(request.getParentId());
        existing.setLevel(request.getLevel());

        return categoryRepository.save(existing);
    }

    @Override
    public void deleteCategory(String id) {
        // Recursively hard-delete this category and all its descendants
        hardDeleteRecursive(id);
    }

    @Override
    public Category renameCategory(String id, CategoryRenameRequest request) {
        Category existing = getCategoryById(id);

        String baseSlug = slugGeneratorService.generateSlug(request.getName());
        String newSlug = ensureUniqueSlug(baseSlug, existing.getSlug());

        existing.setName(request.getName());
        existing.setSlug(newSlug);

        return categoryRepository.save(existing);
    }

    /**
     * Returns a slug that is guaranteed to be unique in the database.
     * If {@code baseSlug} is already taken by another category, appends -2, -3, ... until free.
     *
     * @param baseSlug   the desired slug
     * @param currentSlug the existing slug of the category being updated (excluded from conflict check),
     *                    pass {@code null} for new categories
     */
    private String ensureUniqueSlug(String baseSlug, String currentSlug) {
        String candidate = baseSlug;
        int suffix = 2;
        while (categoryRepository.existsBySlug(candidate)
                && !candidate.equals(currentSlug)) {
            candidate = baseSlug + "-" + suffix++;
        }
        return candidate;
    }

    private void hardDeleteRecursive(String id) {
        // Find and delete all direct children first, then their children, etc.
        List<Category> children = categoryRepository.findByParentId(id);
        for (Category child : children) {
            hardDeleteRecursive(child.getId());
        }
        categoryRepository.deleteById(id);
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
        return categoryRepository.findByLevel(1);
    }

    @Override
    public List<Category> getChildCategories(String parentId) {
        return categoryRepository.findByParentId(parentId);
    }

    @Override
    public List<CategoryTreeNode> getCategoryTree() {
        // Load all categories in one query, then assemble the tree in memory
        List<Category> all = categoryRepository.findAll();

        // Group by parentId
        Map<String, List<Category>> byParent = all.stream()
                .collect(Collectors.groupingBy(
                        c -> c.getParentId() != null ? c.getParentId() : "__root__"
                ));

        // Build nodes for root categories (parentId == null)
        List<Category> roots = byParent.getOrDefault("__root__", List.of());
        return roots.stream()
                .map(c -> buildNode(c, byParent))
                .collect(Collectors.toList());
    }

    @Override
    public void batchSave(CategoryBatchRequest request) {
        // Maps frontend temporary IDs → real MongoDB IDs for within-batch parent resolution
        Map<String, String> tempIdToRealId = new java.util.HashMap<>();

        for (CategoryBatchRequest.Operation op : request.getOperations()) {
            switch (op.getType()) {
                case CREATE -> {
                    if (op.getName() == null || op.getName().isBlank()) {
                        throw new BusinessException("CREATE operation requires a name");
                    }
                    if (op.getLevel() == null) {
                        throw new BusinessException("CREATE operation requires a level");
                    }
                    // Resolve parentId: if it's a temp ID from this batch, replace with real ID
                    String resolvedParentId = op.getParentId() != null
                            ? tempIdToRealId.getOrDefault(op.getParentId(), op.getParentId())
                            : null;
                    String baseSlug = (op.getSlug() != null && !op.getSlug().isBlank())
                            ? op.getSlug()
                            : slugGeneratorService.generateSlug(op.getName());
                    String slug = ensureUniqueSlug(baseSlug, null);
                    Category category = Category.builder()
                            .name(op.getName())
                            .slug(slug)
                            .parentId(resolvedParentId)
                            .level(op.getLevel())
                            .build();
                    Category saved = categoryRepository.save(category);
                    // Register mapping so child categories in this batch can resolve their parentId
                    if (op.getTempId() != null && !op.getTempId().isBlank()) {
                        tempIdToRealId.put(op.getTempId(), saved.getId());
                    }
                }
                case RENAME -> {
                    if (op.getId() == null || op.getId().isBlank()) {
                        throw new BusinessException("RENAME operation requires an id");
                    }
                    if (op.getName() == null || op.getName().isBlank()) {
                        throw new BusinessException("RENAME operation requires a name");
                    }
                    Category existing = getCategoryById(op.getId());
                    String baseSlug = (op.getSlug() != null && !op.getSlug().isBlank())
                            ? op.getSlug()
                            : slugGeneratorService.generateSlug(op.getName());
                    String slug = ensureUniqueSlug(baseSlug, existing.getSlug());
                    existing.setName(op.getName());
                    existing.setSlug(slug);
                    categoryRepository.save(existing);
                }
                case DELETE -> {
                    if (op.getId() == null || op.getId().isBlank()) {
                        throw new BusinessException("DELETE operation requires an id");
                    }
                    hardDeleteRecursive(op.getId());
                }
                default -> throw new BusinessException("Unknown operation type: " + op.getType());
            }
        }
    }

    private CategoryTreeNode buildNode(Category category, Map<String, List<Category>> byParent) {
        List<CategoryTreeNode> children = byParent
                .getOrDefault(category.getId(), List.of())
                .stream()
                .map(c -> buildNode(c, byParent))
                .collect(Collectors.toList());

        return CategoryTreeNode.builder()
                .id(category.getId())
                .name(category.getName())
                .slug(category.getSlug())
                .parentId(category.getParentId())
                .level(category.getLevel())
                .children(children)
                .build();
    }
}
