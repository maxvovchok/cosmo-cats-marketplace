package com.cosmocats.marketplace.application.pricing;

import java.util.UUID;

public interface ProductPriceService {

    ProductPrice getPrice(UUID productId, String currency);
}
