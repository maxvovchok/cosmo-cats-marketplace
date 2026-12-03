package com.cosmocats.marketplace.application.pricing;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductPrice(UUID productId, String currency, BigDecimal price, BigDecimal rate) {
}
