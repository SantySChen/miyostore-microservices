package com.miyostore.productservice.repository;

import com.miyostore.productservice.entity.Product;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * Repository for Product entity.
 */
public interface ProductRepository extends MongoRepository<Product, String> {

    List<Product> findByCategoryIdAndActiveTrue(String categoryId);

    List<Product> findByActiveTrue();

    List<Product> findByTagsContainingAndActiveTrue(String tag);

    boolean existsByNameAndActiveTrue(String name);

    List<Product> findByCategoryIdInAndActiveTrue(Collection<String> categoryIds);

    @Query("{ 'active': true, 'skus': { '$elemMatch': { " +
           "'promotion.available': true, " +
           "'promotion.startTime': { '$lte': ?0 }, " +
           "'promotion.endTime':   { '$gte': ?0 } } } }")
    List<Product> findProductsWithActivePromotion(LocalDateTime now);

    @Query("{ 'active': true, 'skus': { '$elemMatch': { " +
           "'promotion.type': 'LIMITED_TIME', " +
           "'promotion.endTime': { '$lt': ?0 } } } }")
    List<Product> findExpiredLimitedTimeProducts(LocalDateTime now);
}
