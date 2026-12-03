package com.cosmocats.marketplace.application.order;

import com.cosmocats.marketplace.application.exception.InsufficientStockException;
import com.cosmocats.marketplace.application.exception.InvalidOrderStatusTransitionException;
import com.cosmocats.marketplace.application.exception.OrderNotFoundException;
import com.cosmocats.marketplace.application.exception.OrderedProductNotFoundException;
import com.cosmocats.marketplace.application.product.PagedResult;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Placing an order takes stock from every ordered product in one transaction: if any line fails,
 * the stock already taken for the previous lines is rolled back together with the order.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CosmoCatRepository cosmoCatRepository;
    private final Clock clock;

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public Order placeOrder(String customerEmail, List<OrderLine> lines) {
        String email = customerEmail.toLowerCase(Locale.ROOT);
        if (cosmoCatRepository.findByEmail(email).isEmpty()) {
            cosmoCatRepository.save(CosmoCat.builder().name(email.substring(0, email.indexOf('@'))).homePlanet("Unknown").email(email).build());
        }
        List<OrderItem> items = new ArrayList<>();
        for (OrderLine line : mergeSameProducts(lines)) {
            Product product = productRepository.findById(line.productId())
                    .orElseThrow(() -> new OrderedProductNotFoundException(line.productId()));
            if (product.getStockQuantity() < line.quantity()) {
                throw new InsufficientStockException(product.getName(), product.getStockQuantity(), line.quantity());
            }
            productRepository.save(product.toBuilder().stockQuantity(product.getStockQuantity() - line.quantity()).build());
            items.add(new OrderItem(product.getId(), line.quantity(), product.getPrice()));
        }
        Order order = orderRepository.save(Order.place(email, items, Instant.now(clock)));
        log.info("Placed order {} with {} lines for {}", order.getId(), items.size(), email);
        return order;
    }

    /** The same product twice in one request is one order line with the summed quantity. */
    private static List<OrderLine> mergeSameProducts(List<OrderLine> lines) {
        Map<UUID, Integer> quantities = new LinkedHashMap<>();
        lines.forEach(line -> quantities.merge(line.productId(), line.quantity(), Integer::sum));
        return quantities.entrySet().stream().map(entry -> new OrderLine(entry.getKey(), entry.getValue())).toList();
    }

    @Override
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public Order getOrder(UUID orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber).orElseThrow(() -> new OrderNotFoundException(orderNumber));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public PagedResult<Order> getOrders(int page, int size) {
        return new PagedResult<>(orderRepository.findPage(page, size), page, size, orderRepository.count());
    }

    /** Cancelling an order puts its items back on the shelf. */
    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public Order changeStatus(UUID orderNumber, OrderStatus status) {
        Order order = getOrder(orderNumber);
        try {
            order.changeStatus(status);
        } catch (IllegalStateException e) {
            throw new InvalidOrderStatusTransitionException(e.getMessage());
        }
        if (status == OrderStatus.CANCELLED) {
            for (OrderItem item : order.getItems()) {
                productRepository.findById(item.productId()).ifPresent(product -> productRepository.save(
                        product.toBuilder().stockQuantity(product.getStockQuantity() + item.quantity()).build()));
            }
        }
        log.info("Order {} is now {}", orderNumber, status);
        return orderRepository.save(order);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteOrder(UUID orderNumber) {
        if (!orderRepository.deleteByOrderNumber(orderNumber)) {
            throw new OrderNotFoundException(orderNumber);
        }
        log.info("Deleted order {}", orderNumber);
    }
}
