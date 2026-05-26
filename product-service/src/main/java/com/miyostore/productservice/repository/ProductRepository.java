package com.miyostore.productservice.repository;

import com.miyostore.productservice.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * Repository for Product entity.
 */
public interface ProductRepository extends MongoRepository<Product, String> {

    Page<Product> findByCategoryIdAndActiveTrue(String categoryId, Pageable pageable);

    Page<Product> findByActiveTrue(Pageable pageable);

    List<Product> findByTagsContainingAndActiveTrue(String tag);

    boolean existsByNameAndActiveTrue(String name);
}
