package com.miyostore.productservice.repository;

import com.miyostore.productservice.entity.Banner;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface BannerRepository extends MongoRepository<Banner, String> {

    /** All banners ordered by createdAt descending (newest first). */
    List<Banner> findAllByOrderByCreatedAtDesc();
}
