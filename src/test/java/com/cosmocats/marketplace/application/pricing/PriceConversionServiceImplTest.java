package com.cosmocats.marketplace.application.pricing;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PriceConversionServiceImplTest {

    private final PriceConversionService conversion = new PriceConversionServiceImpl();

    @ParameterizedTest
    @CsvSource({"12.99, 0.92, 11.95", "10.00, 41.35, 413.50", "0.05, 0.5, 0.02", "0.15, 0.5, 0.08"})
    void roundsHalfEvenToCents(String amount, String rate, String expected) {
        assertThat(conversion.convert(new BigDecimal(amount), new BigDecimal(rate))).isEqualTo(new BigDecimal(expected));
    }
}
