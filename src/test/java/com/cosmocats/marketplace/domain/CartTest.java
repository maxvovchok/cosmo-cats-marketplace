package com.cosmocats.marketplace.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cosmocats.marketplace.domain.cart.Cart;
import com.cosmocats.marketplace.domain.cart.CartItem;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CartTest {

    private static final UUID YARN = UUID.randomUUID();
    private static final UUID MILK = UUID.randomUUID();

    @Test
    void newCartIsEmptyWithZeroTotal() {
        Cart cart = new Cart(UUID.randomUUID(), "cat@space.io");

        assertThat(cart.isEmpty()).isTrue();
        assertThat(cart.total()).isEqualByComparingTo("0");
        assertThat(cart.getOwnerEmail()).isEqualTo("cat@space.io");
    }

    @Test
    void addingSameProductTwiceMergesQuantity() {
        Cart cart = new Cart(UUID.randomUUID(), "cat@space.io");

        cart.addProduct(YARN, 2, new BigDecimal("12.99"));
        cart.addProduct(YARN, 1, new BigDecimal("12.99"));

        assertThat(cart.getItems()).containsExactly(new CartItem(YARN, 3, new BigDecimal("12.99")));
    }

    @Test
    void totalIsCalculatedFromItemsWithoutFloatingPointErrors() {
        Cart cart = new Cart(UUID.randomUUID(), "cat@space.io");

        cart.addProduct(YARN, 1, new BigDecimal("0.10"));
        cart.addProduct(MILK, 2, new BigDecimal("0.10"));

        assertThat(cart.total()).isEqualByComparingTo("0.30");
    }

    @Test
    void removeProductDropsTheLine() {
        Cart cart = new Cart(UUID.randomUUID(), "cat@space.io");
        cart.addProduct(YARN, 1, BigDecimal.ONE);
        cart.addProduct(MILK, 1, BigDecimal.ONE);

        cart.removeProduct(YARN);

        assertThat(cart.getItems()).extracting(CartItem::productId).containsExactly(MILK);
    }

    @Test
    void itemsCannotBeChangedFromOutside() {
        Cart cart = new Cart(UUID.randomUUID(), "cat@space.io");

        assertThatThrownBy(() -> cart.getItems().add(new CartItem(YARN, 1, BigDecimal.ONE)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void cartItemRejectsNonPositiveQuantity() {
        assertThatThrownBy(() -> new CartItem(YARN, 0, BigDecimal.ONE)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void cartItemRejectsMissingProductOrPrice() {
        assertThatThrownBy(() -> new CartItem(null, 1, BigDecimal.ONE)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CartItem(YARN, 1, null)).isInstanceOf(IllegalArgumentException.class);
    }
}
