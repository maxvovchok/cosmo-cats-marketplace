package com.cosmocats.marketplace.infrastructure.persistence;

import com.cosmocats.marketplace.infrastructure.persistence.entity.ProductEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductJpaRepository extends JpaRepository<ProductEntity, Long> {

    Optional<ProductEntity> findByReference(UUID reference);

    Optional<ProductEntity> findFirstByCategoryIdAndNameIgnoreCase(Long categoryId, String name);

    List<ProductEntity> findByCategoryIdOrderByNameAsc(Long categoryId);

    boolean existsByCategoryId(Long categoryId);
}
