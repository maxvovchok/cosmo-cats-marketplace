package com.cosmocats.marketplace.application.exception;

public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(String productName, int available, int requested) {
        super("Only %d of '%s' left, %d requested".formatted(available, productName, requested));
    }
}
