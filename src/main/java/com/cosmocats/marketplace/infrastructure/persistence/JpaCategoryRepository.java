package com.cosmocats.marketplace.infrastructure.persistence;

import com.cosmocats.marketplace.domain.category.Category;
import com.cosmocats.marketplace.domain.category.CategoryRepository;
import com.cosmocats.marketplace.infrastructure.persistence.entity.CategoryEntity;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaCategoryRepository implements CategoryRepository {

    private final CategoryJpaRepository categoryJpaRepository;
    private final EntityMapper entityMapper;

    @Override
    public List<Category> findAll() {
        return categoryJpaRepository.findAll(Sort.by("name")).stream().map(entityMapper::toCategory).toList();
    }

    @Override
    public Optional<Category> findById(Long id) {
        return id == null ? Optional.empty() : categoryJpaRepository.findById(id).map(entityMapper::toCategory);
    }

    @Override
    public Optional<Category> findByNameIgnoreCase(String name) {
        return categoryJpaRepository.findByNameIgnoreCase(name).map(entityMapper::toCategory);
    }

    @Override
    public Category save(Category category) {
        CategoryEntity entity = category.getId() == null
                ? new CategoryEntity()
                : categoryJpaRepository.findById(category.getId()).orElseGet(CategoryEntity::new);
        entity.setName(category.getName());
        return entityMapper.toCategory(categoryJpaRepository.saveAndFlush(entity));
    }

    @Override
    public boolean deleteById(Long id) {
        Optional<CategoryEntity> entity = categoryJpaRepository.findById(id);
        entity.ifPresent(found -> {
            categoryJpaRepository.delete(found);
            categoryJpaRepository.flush();
        });
        return entity.isPresent();
    }
}
