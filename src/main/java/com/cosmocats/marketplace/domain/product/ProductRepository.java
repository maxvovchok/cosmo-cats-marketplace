package com.cosmocats.marketplace.domain.product;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port for product storage. The application states the contract, infrastructure implements it.
 */
public interface ProductRepository {

    List<Product> findAll();

    Optional<Product> findById(UUID id);

    Optional<Product> findByCategoryIdAndNameIgnoreCase(Long categoryId, String name);

    Product save(Product product);

    boolean deleteById(UUID id);
}
