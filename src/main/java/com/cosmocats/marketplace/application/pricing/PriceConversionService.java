package com.cosmocats.marketplace.application.pricing;

import java.math.BigDecimal;

public interface PriceConversionService {

    /** Base currency of the catalogue. */
    String BASE_CURRENCY = "USD";

    BigDecimal convert(BigDecimal amount, BigDecimal rate);
}
