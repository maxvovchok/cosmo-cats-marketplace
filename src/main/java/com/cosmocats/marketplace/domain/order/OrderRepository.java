package com.cosmocats.marketplace.domain.order;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository {

    Order save(Order order);

    Optional<Order> findByOrderNumber(UUID orderNumber);

    /** Newest orders first. */
    List<Order> findPage(int page, int size);

    long count();

    boolean deleteByOrderNumber(UUID orderNumber);
}
