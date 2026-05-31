package com.miyostore.productservice.repository;

import com.miyostore.productservice.entity.Promotion;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface PromotionRepository extends MongoRepository<Promotion, String> {

    /**
     * All promotions that are active=true AND within their time window right now.
     */
    @Query("{ 'active': true, 'startTime': { $lte: ?0 }, 'endTime': { $gt: ?0 } }")
    List<Promotion> findAllCurrentlyActive(LocalDateTime now);
}

