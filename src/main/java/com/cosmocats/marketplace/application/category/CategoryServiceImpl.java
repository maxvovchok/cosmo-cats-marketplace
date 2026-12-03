package com.cosmocats.marketplace.application.category;

import com.cosmocats.marketplace.application.exception.CategoryAlreadyExistsException;
import com.cosmocats.marketplace.application.exception.CategoryInUseException;
import com.cosmocats.marketplace.application.exception.CategoryNotFoundException;
import com.cosmocats.marketplace.domain.category.Category;
import com.cosmocats.marketplace.domain.category.CategoryRepository;
import com.cosmocats.marketplace.domain.product.ProductRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @Override
    public List<Category> getCategories() {
        return categoryRepository.findAll();
    }

    @Override
    public Category getCategory(Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> new CategoryNotFoundException(id));
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public Category createCategory(String name) {
        ensureNameIsFree(name, null);
        Category created = categoryRepository.save(Category.builder().name(name).build());
        log.info("Created category {} '{}'", created.getId(), name);
        return created;
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public Category renameCategory(Long id, String name) {
        Category category = getCategory(id);
        ensureNameIsFree(name, id);
        return categoryRepository.save(category.toBuilder().name(name).build());
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteCategory(Long id) {
        getCategory(id);
        if (productRepository.existsByCategoryId(id)) {
            throw new CategoryInUseException(id);
        }
        categoryRepository.deleteById(id);
        log.info("Deleted category {}", id);
    }

    private void ensureNameIsFree(String name, Long excludedId) {
        categoryRepository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getId().equals(excludedId))
                .ifPresent(existing -> {
                    throw new CategoryAlreadyExistsException(name);
                });
    }
}
