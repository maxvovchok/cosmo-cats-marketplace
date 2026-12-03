package com.cosmocats.marketplace.application.exception;

import java.util.UUID;

public class OrderedProductNotFoundException extends RuntimeException {

    public OrderedProductNotFoundException(UUID productId) {
        super("Ordered product %s does not exist".formatted(productId));
    }
}
