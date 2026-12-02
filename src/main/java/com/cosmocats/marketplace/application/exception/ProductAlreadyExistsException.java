package com.cosmocats.marketplace.application.exception;

public class ProductAlreadyExistsException extends RuntimeException {

    public ProductAlreadyExistsException(String name, Long categoryId) {
        super("Product '%s' already exists in category %d".formatted(name, categoryId));
    }
}
