package com.cosmocats.marketplace.web.order.dto;

import com.cosmocats.marketplace.domain.order.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponseDto(
        UUID orderNumber,
        String customerEmail,
        OrderStatus status,
        Instant createdAt,
        List<OrderItemResponseDto> items,
        BigDecimal total) {

    public record OrderItemResponseDto(UUID productId, int quantity, BigDecimal unitPrice) {
    }
}
