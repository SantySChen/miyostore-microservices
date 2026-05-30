package com.miyostore.productservice.repository;

import com.miyostore.productservice.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * Repository for Product entity.
 */
public interface ProductRepository extends MongoRepository<Product, String> {

    Page<Product> findByCategoryIdAndActiveTrue(String categoryId, Pageable pageable);

    Page<Product> findByActiveTrue(Pageable pageable);

    List<Product> findByTagsContainingAndActiveTrue(String tag);

    boolean existsByNameAndActiveTrue(String name);

    /** Find products whose categoryId is in the given set (for subtree queries). */
    Page<Product> findByCategoryIdInAndActiveTrue(Collection<String> categoryIds, Pageable pageable);

    /**
     * Finds active products where at least one SKU has a promotion
     * that is currently within its valid time window.
     */
    @Query("{ 'active': true, 'skus': { '$elemMatch': { " +
           "'promotion.available': true, " +
           "'promotion.startTime': { '$lte': ?0 }, " +
           "'promotion.endTime':   { '$gte': ?0 } } } }")
    Page<Product> findProductsWithActivePromotion(LocalDateTime now, Pageable pageable);

    /**
     * Finds active products where at least one SKU has a LIMITED_TIME promotion
     * that has already expired — used by the scheduler to deactivate them.
     */
    @Query("{ 'active': true, 'skus': { '$elemMatch': { " +
           "'promotion.type': 'LIMITED_TIME', " +
           "'promotion.endTime': { '$lt': ?0 } } } }")
    List<Product> findExpiredLimitedTimeProducts(LocalDateTime now);
}
