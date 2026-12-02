package com.cosmocats.marketplace.infrastructure.persistence;

import com.cosmocats.marketplace.domain.product.Product;
import com.cosmocats.marketplace.domain.product.ProductRepository;
import com.cosmocats.marketplace.infrastructure.persistence.entity.ProductEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaProductRepository implements ProductRepository {

    /** Must stay in step with the {@code idx_product_name} index on {@code lower(name)}. */
    private static final Sort PAGE_ORDER = Sort.by(Sort.Order.asc("name").ignoreCase(), Sort.Order.asc("reference"));

    private final ProductJpaRepository productJpaRepository;
    private final CategoryJpaRepository categoryJpaRepository;
    private final EntityMapper entityMapper;

    @Override
    public List<Product> findPage(int page, int size) {
        return productJpaRepository.findAll(PageRequest.of(page, size, PAGE_ORDER)).map(entityMapper::toProduct).getContent();
    }

    @Override
    public long count() {
        return productJpaRepository.count();
    }

    @Override
    public List<Product> findByCategoryId(Long categoryId) {
        return productJpaRepository.findByCategoryIdOrderByNameAsc(categoryId).stream().map(entityMapper::toProduct).toList();
    }

    @Override
    public Optional<Product> findById(UUID id) {
        return productJpaRepository.findByReference(id).map(entityMapper::toProduct);
    }

    @Override
    public Optional<Product> findByCategoryIdAndNameIgnoreCase(Long categoryId, String name) {
        return productJpaRepository.findFirstByCategoryIdAndNameIgnoreCase(categoryId, name).map(entityMapper::toProduct);
    }

    @Override
    public boolean existsByCategoryId(Long categoryId) {
        return productJpaRepository.existsByCategoryId(categoryId);
    }

    @Override
    public Product save(Product product) {
        ProductEntity entity = productJpaRepository.findByReference(product.getId()).orElseGet(() -> {
            ProductEntity created = new ProductEntity();
            created.setReference(product.getId());
            return created;
        });
        entity.setName(product.getName());
        entity.setDescription(product.getDescription());
        entity.setPrice(product.getPrice());
        entity.setStockQuantity(product.getStockQuantity());
        entity.setCategory(categoryJpaRepository.getReferenceById(product.getCategoryId()));
        entity.setSellerEmail(product.getSellerEmail());
        // flush now, so a broken constraint surfaces inside the service call, not at commit time
        return entityMapper.toProduct(productJpaRepository.saveAndFlush(entity));
    }

    @Override
    public boolean deleteById(UUID id) {
        Optional<ProductEntity> entity = productJpaRepository.findByReference(id);
        entity.ifPresent(found -> {
            productJpaRepository.delete(found);
            productJpaRepository.flush();
        });
        return entity.isPresent();
    }
}
