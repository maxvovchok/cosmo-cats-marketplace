package com.cosmocats.marketplace.domain.product;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port for product storage. The application states the contract, infrastructure implements it.
 */
public interface ProductRepository {

    /** Products sorted by name (case-insensitive), then by id. */
    List<Product> findPage(int page, int size);

    long count();

    List<Product> findByCategoryId(Long categoryId);

    Optional<Product> findById(UUID id);

    Optional<Product> findByCategoryIdAndNameIgnoreCase(Long categoryId, String name);

    boolean existsByCategoryId(Long categoryId);

    Product save(Product product);

    boolean deleteById(UUID id);
}
