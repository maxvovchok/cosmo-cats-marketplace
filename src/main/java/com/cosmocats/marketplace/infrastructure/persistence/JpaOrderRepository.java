package com.cosmocats.marketplace.infrastructure.persistence;

import com.cosmocats.marketplace.domain.order.Order;
import com.cosmocats.marketplace.domain.order.OrderItem;
import com.cosmocats.marketplace.domain.order.OrderRepository;
import com.cosmocats.marketplace.infrastructure.persistence.entity.OrderEntity;
import com.cosmocats.marketplace.infrastructure.persistence.entity.OrderItemEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaOrderRepository implements OrderRepository {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("orderNumber"));

    private final OrderJpaRepository orderJpaRepository;
    private final ProductJpaRepository productJpaRepository;
    private final CosmoCatJpaRepository cosmoCatJpaRepository;
    private final EntityMapper entityMapper;

    /** New orders are inserted with their lines; for stored orders only the status can change. */
    @Override
    public Order save(Order order) {
        OrderEntity entity = orderJpaRepository.loadByOrderNumber(order.getId()).orElseGet(() -> newEntity(order));
        entity.setStatus(order.getStatus());
        return entityMapper.toOrder(orderJpaRepository.saveAndFlush(entity));
    }

    private OrderEntity newEntity(Order order) {
        OrderEntity entity = new OrderEntity();
        entity.setOrderNumber(order.getId());
        entity.setCreatedAt(order.getCreatedAt());
        entity.setCustomer(cosmoCatJpaRepository.findByEmailIgnoreCase(order.getCustomerEmail())
                .orElseThrow(() -> new IllegalStateException("Customer of a new order must be stored first")));
        for (OrderItem item : order.getItems()) {
            OrderItemEntity line = new OrderItemEntity();
            line.setProduct(productJpaRepository.findByReference(item.productId())
                    .orElseThrow(() -> new IllegalStateException("Ordered product must exist: " + item.productId())));
            line.setQuantity(item.quantity());
            line.setUnitPrice(item.unitPrice());
            entity.addItem(line);
        }
        return entity;
    }

    @Override
    public Optional<Order> findByOrderNumber(UUID orderNumber) {
        return orderJpaRepository.loadByOrderNumber(orderNumber).map(entityMapper::toOrder);
    }

    @Override
    public List<Order> findPage(int page, int size) {
        return orderJpaRepository.findAll(PageRequest.of(page, size, NEWEST_FIRST)).map(entityMapper::toOrder).getContent();
    }

    @Override
    public long count() {
        return orderJpaRepository.count();
    }

    @Override
    public boolean deleteByOrderNumber(UUID orderNumber) {
        Optional<OrderEntity> entity = orderJpaRepository.loadByOrderNumber(orderNumber);
        entity.ifPresent(found -> {
            orderJpaRepository.delete(found);
            orderJpaRepository.flush();
        });
        return entity.isPresent();
    }
}
