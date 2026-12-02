package com.cosmocats.marketplace.application.product;

import java.util.List;

/** One page of results, independent of the web layer. */
public record PagedResult<T>(List<T> content, int page, int size, long totalElements) {

    public int totalPages() {
        return size == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
    }
}
