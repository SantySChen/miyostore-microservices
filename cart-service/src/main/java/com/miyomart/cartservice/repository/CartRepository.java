package com.miyomart.cartservice.repository;

import com.miyomart.cartservice.entity.Cart;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

/**
 * Repository for Cart entity.
 */
public interface CartRepository extends MongoRepository<Cart, String> {

    Optional<Cart> findByUserId(Long userId);
}
