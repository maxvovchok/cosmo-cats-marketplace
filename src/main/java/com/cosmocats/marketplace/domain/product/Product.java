package com.cosmocats.marketplace.domain.product;

import java.math.BigDecimal;
import java.util.UUID;
import lombok.Builder;
import lombok.Value;

/**
 * A good sold on the marketplace. Money is {@link BigDecimal}, never floating point.
 */
@Value
@Builder(toBuilder = true)
public class Product {
    UUID id;
    String name;
    String description;
    BigDecimal price;
    int stockQuantity;
    Long categoryId;
    String sellerEmail;
}
