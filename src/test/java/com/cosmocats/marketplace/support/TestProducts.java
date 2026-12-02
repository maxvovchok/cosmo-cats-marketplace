package com.cosmocats.marketplace.support;

import com.cosmocats.marketplace.domain.product.Product;
import java.math.BigDecimal;
import java.util.UUID;

/** Ready-made products for tests. */
public final class TestProducts {

    private TestProducts() {
    }

    public static Product starYarn() {
        return Product.builder()
                .id(UUID.fromString("11111111-1111-1111-1111-111111111111"))
                .name("Star Yarn")
                .description("Floats in zero gravity")
                .price(new BigDecimal("12.99"))
                .stockQuantity(10)
                .categoryId(1L)
                .sellerEmail("seller@cosmo-cats.space")
                .build();
    }

    public static Product named(String name) {
        return starYarn().toBuilder().id(UUID.randomUUID()).name(name).build();
    }
}
