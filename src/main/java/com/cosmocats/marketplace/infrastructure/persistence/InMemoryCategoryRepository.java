package com.cosmocats.marketplace.infrastructure.persistence;

import com.cosmocats.marketplace.domain.category.Category;
import com.cosmocats.marketplace.domain.category.CategoryRepository;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryCategoryRepository implements CategoryRepository {

    private final Map<Long, Category> categories = Map.of(
            1L, Category.builder().id(1L).name("Toys").build(),
            2L, Category.builder().id(2L).name("Food").build(),
            3L, Category.builder().id(3L).name("Spaceship equipment").build());

    @Override
    public Optional<Category> findById(Long id) {
        return Optional.ofNullable(id == null ? null : categories.get(id));
    }
}
