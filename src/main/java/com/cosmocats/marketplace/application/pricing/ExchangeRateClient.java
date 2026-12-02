package com.cosmocats.marketplace.application.pricing;

import java.math.BigDecimal;

/** Port to a third-party exchange rate service. */
public interface ExchangeRateClient {

    /** Rate to convert one unit of {@code base} into {@code target}. */
    BigDecimal getRate(String base, String target);
}
