package com.cosmocats.marketplace.domain.order;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * A line of an order. {@code unitPrice} is a snapshot of the price at checkout time.
 */
public record OrderItem(UUID productId, int quantity, BigDecimal unitPrice) {

    public BigDecimal subtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
