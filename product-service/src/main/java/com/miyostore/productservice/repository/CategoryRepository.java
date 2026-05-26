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
}
