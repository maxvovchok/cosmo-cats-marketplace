package com.cosmocats.marketplace.infrastructure.persistence;

import com.cosmocats.marketplace.infrastructure.persistence.entity.OrderEntity;
import java.util.Optional;
import java.util.UUID;

/** Loads orders by their natural id through Hibernate's natural-id API (and its natural-id cache resolution). */
public interface OrderNaturalIdRepository {

    Optional<OrderEntity> loadByOrderNumber(UUID orderNumber);
}
