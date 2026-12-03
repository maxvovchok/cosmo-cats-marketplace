package com.cosmocats.marketplace.infrastructure.exchangerate;

import java.math.BigDecimal;

public record ExchangeRateResponse(String base, String target, BigDecimal rate) {
}
