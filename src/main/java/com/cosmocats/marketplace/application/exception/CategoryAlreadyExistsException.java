package com.cosmocats.marketplace.application.exception;

public class CategoryAlreadyExistsException extends RuntimeException {

    public CategoryAlreadyExistsException(String name) {
        super("Category '%s' already exists".formatted(name));
    }
}
