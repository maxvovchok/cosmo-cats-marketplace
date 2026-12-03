package com.cosmocats.marketplace.application.order;

import static com.cosmocats.marketplace.support.TestProducts.starYarn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cosmocats.marketplace.application.exception.InsufficientStockException;
import com.cosmocats.marketplace.application.exception.InvalidOrderStatusTransitionException;
import com.cosmocats.marketplace.application.exception.OrderNotFoundException;
import com.cosmocats.marketplace.application.exception.OrderedProductNotFoundException;
import com.cosmocats.marketplace.domain.cat.CosmoCat;
import com.cosmocats.marketplace.domain.cat.CosmoCatRepository;
import com.cosmocats.marketplace.domain.order.Order;
import com.cosmocats.marketplace.domain.order.OrderItem;
import com.cosmocats.marketplace.domain.order.OrderRepository;
import com.cosmocats.marketplace.domain.order.OrderStatus;
import com.cosmocats.marketplace.domain.product.Product;
import com.cosmocats.marketplace.domain.product.ProductRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CosmoCatRepository cosmoCatRepository;

    private OrderServiceImpl orderService;

    private final Product yarn = starYarn();

    @BeforeEach
    void setUp() {
        orderService = new OrderServiceImpl(orderRepository, productRepository, cosmoCatRepository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void placeOrderTakesStockAndSnapshotsPrice() {
        when(cosmoCatRepository.findByEmail("luna@space.io")).thenReturn(Optional.of(CosmoCat.builder().email("luna@space.io").build()));
        when(productRepository.findById(yarn.getId())).thenReturn(Optional.of(yarn));
        when(orderRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Order order = orderService.placeOrder("Luna@space.io", List.of(new OrderLine(yarn.getId(), 2), new OrderLine(yarn.getId(), 1)));

        assertThat(order.getItems()).containsExactly(new OrderItem(yarn.getId(), 3, yarn.getPrice()));
        assertThat(order.getCreatedAt()).isEqualTo(NOW);
        assertThat(order.getCustomerEmail()).isEqualTo("luna@space.io");
        ArgumentCaptor<Product> saved = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(saved.capture());
        assertThat(saved.getValue().getStockQuantity()).isEqualTo(7);
    }

    @Test
    void newCustomerIsRegisteredByEmail() {
        when(cosmoCatRepository.findByEmail("new.cat@space.io")).thenReturn(Optional.empty());
        when(productRepository.findById(yarn.getId())).thenReturn(Optional.of(yarn));
        when(orderRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        orderService.placeOrder("new.cat@space.io", List.of(new OrderLine(yarn.getId(), 1)));

        ArgumentCaptor<CosmoCat> cat = ArgumentCaptor.forClass(CosmoCat.class);
        verify(cosmoCatRepository).save(cat.capture());
        assertThat(cat.getValue().getName()).isEqualTo("new.cat");
    }

    @Test
    void unknownProductIsRejected() {
        UUID missing = UUID.randomUUID();
        when(cosmoCatRepository.findByEmail(any())).thenReturn(Optional.of(CosmoCat.builder().build()));
        when(productRepository.findById(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.placeOrder("a@b.io", List.of(new OrderLine(missing, 1))))
                .isInstanceOf(OrderedProductNotFoundException.class);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void notEnoughStockIsRejected() {
        when(cosmoCatRepository.findByEmail(any())).thenReturn(Optional.of(CosmoCat.builder().build()));
        when(productRepository.findById(yarn.getId())).thenReturn(Optional.of(yarn));

        assertThatThrownBy(() -> orderService.placeOrder("a@b.io", List.of(new OrderLine(yarn.getId(), 11))))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Only 10");
        verify(productRepository, never()).save(any());
    }

    private Order storedOrder() {
        return Order.restore(UUID.randomUUID(), "a@b.io", List.of(new OrderItem(yarn.getId(), 2, yarn.getPrice())), NOW, OrderStatus.CREATED);
    }

    @Test
    void getOrderAndPage() {
        Order order = storedOrder();
        when(orderRepository.findByOrderNumber(order.getId())).thenReturn(Optional.of(order));
        when(orderRepository.findPage(0, 5)).thenReturn(List.of(order));
        when(orderRepository.count()).thenReturn(1L);

        assertThat(orderService.getOrder(order.getId())).isSameAs(order);
        assertThat(orderService.getOrders(0, 5).content()).containsExactly(order);
    }

    @Test
    void missingOrderIsNotFound() {
        UUID number = UUID.randomUUID();
        when(orderRepository.findByOrderNumber(number)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getOrder(number)).isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void payingChangesOnlyStatus() {
        Order order = storedOrder();
        when(orderRepository.findByOrderNumber(order.getId())).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        assertThat(orderService.changeStatus(order.getId(), OrderStatus.PAID).getStatus()).isEqualTo(OrderStatus.PAID);
        verify(productRepository, never()).save(any());
    }

    @Test
    void cancellingPutsItemsBackOnTheShelf() {
        Order order = storedOrder();
        when(orderRepository.findByOrderNumber(order.getId())).thenReturn(Optional.of(order));
        when(productRepository.findById(yarn.getId())).thenReturn(Optional.of(yarn));
        when(orderRepository.save(order)).thenReturn(order);

        orderService.changeStatus(order.getId(), OrderStatus.CANCELLED);

        ArgumentCaptor<Product> saved = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(saved.capture());
        assertThat(saved.getValue().getStockQuantity()).isEqualTo(12);
    }

    @Test
    void forbiddenTransitionIsReported() {
        Order order = storedOrder();
        when(orderRepository.findByOrderNumber(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.changeStatus(order.getId(), OrderStatus.DELIVERED))
                .isInstanceOf(InvalidOrderStatusTransitionException.class);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void deleteOrder() {
        UUID number = UUID.randomUUID();
        when(orderRepository.deleteByOrderNumber(number)).thenReturn(true, false);

        orderService.deleteOrder(number);
        assertThatThrownBy(() -> orderService.deleteOrder(number)).isInstanceOf(OrderNotFoundException.class);
    }
}
