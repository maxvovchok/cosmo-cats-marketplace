package com.cosmocats.marketplace.web.order.dto;

import com.cosmocats.marketplace.domain.order.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record OrderStatusRequestDto(@NotNull OrderStatus status) {
}
