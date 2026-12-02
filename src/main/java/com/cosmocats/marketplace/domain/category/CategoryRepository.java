package com.cosmocats.marketplace.domain.category;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository {

    List<Category> findAll();

    Optional<Category> findById(Long id);

    Optional<Category> findByNameIgnoreCase(String name);

    Category save(Category category);

    boolean deleteById(Long id);
}
