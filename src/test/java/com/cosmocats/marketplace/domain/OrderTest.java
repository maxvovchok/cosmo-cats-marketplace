package com.cosmocats.marketplace.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cosmocats.marketplace.domain.cart.Cart;
import com.cosmocats.marketplace.domain.order.Order;
import com.cosmocats.marketplace.domain.order.OrderItem;
import com.cosmocats.marketplace.domain.order.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OrderTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    private static Cart cartWithYarn() {
        Cart cart = new Cart(UUID.randomUUID(), "cat@space.io");
        cart.addProduct(UUID.randomUUID(), 2, new BigDecimal("12.99"));
        return cart;
    }

    @Test
    void checkoutCopiesCartItemsWithPriceSnapshot() {
        Cart cart = cartWithYarn();

        Order order = Order.checkout(cart, NOW);

        assertThat(order.getId()).isNotNull();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
        assertThat(order.getCreatedAt()).isEqualTo(NOW);
        assertThat(order.getCustomerEmail()).isEqualTo("cat@space.io");
        assertThat(order.getItems()).extracting(OrderItem::quantity).containsExactly(2);
        assertThat(order.total()).isEqualByComparingTo("25.98");
    }

    @Test
    void laterCartChangesDoNotChangeTheOrder() {
        Cart cart = cartWithYarn();
        Order order = Order.checkout(cart, NOW);

        cart.addProduct(UUID.randomUUID(), 1, BigDecimal.TEN);

        assertThat(order.getItems()).hasSize(1);
    }

    @Test
    void placeAndRestore() {
        UUID product = UUID.randomUUID();
        Order placed = Order.place("cat@space.io", List.of(new OrderItem(product, 1, BigDecimal.TEN)), NOW);
        Order restored = Order.restore(placed.getId(), "cat@space.io", placed.getItems(), NOW, OrderStatus.SHIPPED);

        assertThat(placed.getStatus()).isEqualTo(OrderStatus.CREATED);
        assertThat(restored.getStatus()).isEqualTo(OrderStatus.SHIPPED);
        assertThat(restored.total()).isEqualByComparingTo("10");
        assertThatThrownBy(() -> Order.place("cat@space.io", List.of(), NOW)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void emptyCartCannotBeCheckedOut() {
        Cart empty = new Cart(UUID.randomUUID(), "cat@space.io");

        assertThatThrownBy(() -> Order.checkout(empty, NOW)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void allowedTransitionChangesStatus() {
        Order order = Order.checkout(cartWithYarn(), NOW);

        order.changeStatus(OrderStatus.PAID);
        order.changeStatus(OrderStatus.SHIPPED);
        order.changeStatus(OrderStatus.DELIVERED);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.DELIVERED);
    }

    @Test
    void forbiddenTransitionIsRejected() {
        Order order = Order.checkout(cartWithYarn(), NOW);
        order.changeStatus(OrderStatus.CANCELLED);

        assertThatThrownBy(() -> order.changeStatus(OrderStatus.SHIPPED)).isInstanceOf(IllegalStateException.class);
    }

    @ParameterizedTest
    @CsvSource({
            "CREATED, PAID, true", "CREATED, CANCELLED, true", "CREATED, SHIPPED, false",
            "PAID, SHIPPED, true", "PAID, CANCELLED, true", "PAID, DELIVERED, false",
            "SHIPPED, DELIVERED, true", "SHIPPED, CANCELLED, false",
            "DELIVERED, CANCELLED, false", "CANCELLED, PAID, false"})
    void statusTransitions(OrderStatus from, OrderStatus to, boolean allowed) {
        assertThat(from.canTransitionTo(to)).isEqualTo(allowed);
    }
}
