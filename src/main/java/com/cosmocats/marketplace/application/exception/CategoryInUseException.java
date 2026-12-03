package com.cosmocats.marketplace.application.exception;

public class CategoryInUseException extends RuntimeException {

    public CategoryInUseException(Long id) {
        super("Category %d still has products".formatted(id));
    }
}
