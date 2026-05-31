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

    // ── Non-pageable (used by getProducts, scheduler, etc.) ───────────────────
    List<Product> findByCategoryIdAndActiveTrue(String categoryId);
    List<Product> findByActiveTrue();
    List<Product> findByTagsContainingAndActiveTrue(String tag);
    boolean existsByNameAndActiveTrue(String name);
    List<Product> findByCategoryId(String categoryId);

    @Query("{ 'active': true, 'skus': { '$elemMatch': { " +
           "'promotion.type': 'LIMITED_TIME', " +
           "'promotion.endTime': { '$lt': ?0 } } } }")
    List<Product> findExpiredLimitedTimeProducts(LocalDateTime now);

    // ── Pageable (used by infinite-scroll summary endpoints) ─────────────────
    Page<Product> findByCategoryIdAndActiveTrue(String categoryId, Pageable pageable);
    Page<Product> findByActiveTrue(Pageable pageable);
    Page<Product> findByCategoryIdInAndActiveTrue(Collection<String> categoryIds, Pageable pageable);
    Page<Product> findByCategoryId(String categoryId, Pageable pageable);
    Page<Product> findByCategoryIdIn(Collection<String> categoryIds, Pageable pageable);

    @Query("{ 'skus': { '$elemMatch': { " +
           "'promotion.available': true, " +
           "'promotion.startTime': { '$lte': ?0 }, " +
           "'promotion.endTime':   { '$gte': ?0 } } } }")
    Page<Product> findProductsWithActivePromotion(LocalDateTime now, Pageable pageable);

    /** Find all products that contain at least one SKU whose skuId is in the given set. */
    @Query("{ 'skus.skuId': { '$in': ?0 } }")
    List<Product> findBySkusSkuIdIn(Collection<String> skuIds);

    /** Find products belonging to any of the given category IDs (non-pageable). */
    List<Product> findByCategoryIdIn(Collection<String> categoryIds);
}
