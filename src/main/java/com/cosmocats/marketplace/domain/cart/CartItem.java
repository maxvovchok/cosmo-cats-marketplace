package com.cosmocats.marketplace.domain.cart;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * A product in the cart with the price the cat saw when adding it.
 */
public record CartItem(UUID productId, int quantity, BigDecimal unitPrice) {

    public CartItem {
        if (productId == null || unitPrice == null) {
            throw new IllegalArgumentException("Cart item needs a product and a price");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
    }

    public BigDecimal subtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
