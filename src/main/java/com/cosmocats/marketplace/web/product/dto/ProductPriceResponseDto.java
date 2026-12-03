package com.cosmocats.marketplace.web.product.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductPriceResponseDto(UUID productId, String currency, BigDecimal price, BigDecimal rate) {
}
