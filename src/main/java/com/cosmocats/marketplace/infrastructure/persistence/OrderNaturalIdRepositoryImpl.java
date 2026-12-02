package com.cosmocats.marketplace.infrastructure.persistence;

import com.cosmocats.marketplace.infrastructure.persistence.entity.OrderEntity;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.hibernate.Session;

@RequiredArgsConstructor
public class OrderNaturalIdRepositoryImpl implements OrderNaturalIdRepository {

    private final EntityManager entityManager;

    @Override
    public Optional<OrderEntity> loadByOrderNumber(UUID orderNumber) {
        return entityManager.unwrap(Session.class)
                .bySimpleNaturalId(OrderEntity.class)
                .loadOptional(orderNumber);
    }
}
