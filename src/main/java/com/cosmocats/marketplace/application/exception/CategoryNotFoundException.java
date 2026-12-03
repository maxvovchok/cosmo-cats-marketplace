package com.cosmocats.marketplace.application.exception;

public class CategoryNotFoundException extends RuntimeException {

    public CategoryNotFoundException(Long id) {
        super("Category %s does not exist".formatted(id));
    }
}
