package com.cosmocats.marketplace.application.pricing;

import com.cosmocats.marketplace.application.product.ProductService;
import com.cosmocats.marketplace.domain.product.Product;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProductPriceServiceImpl implements ProductPriceService {

    private final ProductService productService;
    private final ExchangeRateClient exchangeRateClient;
    private final PriceConversionService priceConversionService;

    @Override
    public ProductPrice getPrice(UUID productId, String currency) {
        Product product = productService.getProduct(productId);
        if (PriceConversionService.BASE_CURRENCY.equals(currency)) {
            return new ProductPrice(productId, currency, product.getPrice(), BigDecimal.ONE);
        }
        BigDecimal rate = exchangeRateClient.getRate(PriceConversionService.BASE_CURRENCY, currency);
        return new ProductPrice(productId, currency, priceConversionService.convert(product.getPrice(), rate), rate);
    }
}
