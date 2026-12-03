package com.cosmocats.marketplace.application.pricing;

import static com.cosmocats.marketplace.support.TestProducts.starYarn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.cosmocats.marketplace.application.product.ProductService;
import com.cosmocats.marketplace.domain.product.Product;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductPriceServiceImplTest {

    @Mock
    private ProductService productService;

    @Mock
    private ExchangeRateClient exchangeRateClient;

    private ProductPriceServiceImpl priceService;

    private final Product yarn = starYarn();

    @BeforeEach
    void setUp() {
        priceService = new ProductPriceServiceImpl(productService, exchangeRateClient, new PriceConversionServiceImpl());
        when(productService.getProduct(yarn.getId())).thenReturn(yarn);
    }

    @Test
    void convertsWithRateFromExchangeService() {
        when(exchangeRateClient.getRate("USD", "EUR")).thenReturn(new BigDecimal("0.92"));

        ProductPrice price = priceService.getPrice(yarn.getId(), "EUR");

        assertThat(price.productId()).isEqualTo(yarn.getId());
        assertThat(price.currency()).isEqualTo("EUR");
        assertThat(price.rate()).isEqualByComparingTo("0.92");
        assertThat(price.price()).isEqualByComparingTo("11.95");
    }

    @Test
    void baseCurrencyDoesNotCallExchangeService() {
        ProductPrice price = priceService.getPrice(yarn.getId(), "USD");

        assertThat(price.price()).isEqualByComparingTo("12.99");
        assertThat(price.rate()).isEqualByComparingTo("1");
        verifyNoInteractions(exchangeRateClient);
    }
}
