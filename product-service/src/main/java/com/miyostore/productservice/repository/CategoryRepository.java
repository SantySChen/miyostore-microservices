package com.miyostore.productservice.repository;

import com.miyostore.productservice.entity.Category;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Category entity.
 */
public interface CategoryRepository extends MongoRepository<Category, String> {

    Optional<Category> findBySlug(String slug);

    List<Category> findByParentIdAndActiveTrue(String parentId);

    List<Category> findByLevelAndActiveTrue(Integer level);

    boolean existsBySlug(String slug);

    // Load all active categories at once (used to build the full tree in memory)
    List<Category> findByActiveTrue();

    // Used for cascade delete: find all children of a parent
    List<Category> findByParentId(String parentId);
}
