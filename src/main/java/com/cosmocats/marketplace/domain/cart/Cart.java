package com.cosmocats.marketplace.domain.cart;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.Getter;

/**
 * Shopping cart of a cosmo cat. The total is always calculated from the items, never stored.
 */
@Getter
public class Cart {

    private final UUID id;
    private final String ownerEmail;
    private final List<CartItem> items = new ArrayList<>();

    public Cart(UUID id, String ownerEmail) {
        this.id = id;
        this.ownerEmail = ownerEmail;
    }

    /** Adds a product; the same product added twice increases the quantity. */
    public void addProduct(UUID productId, int quantity, BigDecimal unitPrice) {
        CartItem added = new CartItem(productId, quantity, unitPrice);
        for (int i = 0; i < items.size(); i++) {
            CartItem existing = items.get(i);
            if (existing.productId().equals(productId)) {
                items.set(i, new CartItem(productId, existing.quantity() + quantity, unitPrice));
                return;
            }
        }
        items.add(added);
    }

    public void removeProduct(UUID productId) {
        items.removeIf(item -> item.productId().equals(productId));
    }

    public List<CartItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public BigDecimal total() {
        return items.stream().map(CartItem::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }
}
