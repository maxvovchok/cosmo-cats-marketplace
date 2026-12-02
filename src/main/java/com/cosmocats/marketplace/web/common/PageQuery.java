package com.cosmocats.marketplace.web.common;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** {@code page} / {@code size} query parameters, reusable by any list endpoint. */
public record PageQuery(@Min(0) @Max(100_000) Integer page, @Min(1) @Max(100) Integer size) {

    public static final int DEFAULT_SIZE = 20;

    public int pageOrDefault() {
        return page == null ? 0 : page;
    }

    public int sizeOrDefault() {
        return size == null ? DEFAULT_SIZE : size;
    }
}
