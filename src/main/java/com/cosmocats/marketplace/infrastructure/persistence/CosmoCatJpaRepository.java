package com.cosmocats.marketplace.infrastructure.persistence;

import com.cosmocats.marketplace.infrastructure.persistence.entity.CosmoCatEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CosmoCatJpaRepository extends JpaRepository<CosmoCatEntity, Long> {

    Optional<CosmoCatEntity> findByEmailIgnoreCase(String email);
}
