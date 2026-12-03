package com.cosmocats.marketplace.infrastructure.persistence;

import java.util.UUID;

/** Projection: only the columns the report needs, not whole entities. */
public interface PopularProductView {

    UUID getProductId();

    String getProductName();

    Long getTotalQuantity();

    Long getOrderCount();
}
