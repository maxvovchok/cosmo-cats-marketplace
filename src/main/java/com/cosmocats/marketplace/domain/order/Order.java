package com.cosmocats.marketplace.domain.order;

import com.cosmocats.marketplace.domain.cart.Cart;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.Getter;

/**
 * An order placed from a cart. Status changes only through the allowed transitions.
 */
@Getter
public class Order {

    private final UUID id;
    private final String customerEmail;
    private final List<OrderItem> items;
    private final Instant createdAt;
    private OrderStatus status;

    private Order(UUID id, String customerEmail, List<OrderItem> items, Instant createdAt) {
        this.id = id;
        this.customerEmail = customerEmail;
        this.items = List.copyOf(items);
        this.createdAt = createdAt;
        this.status = OrderStatus.CREATED;
    }

    /** A new order from order lines; prices in the lines are the snapshot at ordering time. */
    public static Order place(String customerEmail, List<OrderItem> items, Instant now) {
        if (items.isEmpty()) {
            throw new IllegalStateException("An order needs at least one item");
        }
        return new Order(UUID.randomUUID(), customerEmail, items, now);
    }

    /** Rebuilds an order that is already stored. */
    public static Order restore(UUID id, String customerEmail, List<OrderItem> items, Instant createdAt, OrderStatus status) {
        Order order = new Order(id, customerEmail, items, createdAt);
        order.status = status;
        return order;
    }

    public static Order checkout(Cart cart, Instant now) {
        if (cart.isEmpty()) {
            throw new IllegalStateException("Cannot place an order from an empty cart");
        }
        List<OrderItem> items = cart.getItems().stream()
                .map(item -> new OrderItem(item.productId(), item.quantity(), item.unitPrice()))
                .toList();
        return new Order(UUID.randomUUID(), cart.getOwnerEmail(), items, now);
    }

    public BigDecimal total() {
        return items.stream().map(OrderItem::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void changeStatus(OrderStatus next) {
        if (!status.canTransitionTo(next)) {
            throw new IllegalStateException("Order cannot go from " + status + " to " + next);
        }
        status = next;
    }
}
