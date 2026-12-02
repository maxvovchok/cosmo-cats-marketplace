package com.cosmocats.marketplace.application.order;

import com.cosmocats.marketplace.application.product.PagedResult;
import com.cosmocats.marketplace.domain.order.Order;
import com.cosmocats.marketplace.domain.order.OrderStatus;
import java.util.List;
import java.util.UUID;

public interface OrderService {

    Order placeOrder(String customerEmail, List<OrderLine> lines);

    Order getOrder(UUID orderNumber);

    PagedResult<Order> getOrders(int page, int size);

    Order changeStatus(UUID orderNumber, OrderStatus status);

    void deleteOrder(UUID orderNumber);
}
