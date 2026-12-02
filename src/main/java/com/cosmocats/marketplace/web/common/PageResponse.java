package com.cosmocats.marketplace.web.common;

import com.cosmocats.marketplace.application.product.PagedResult;
import java.util.List;
import java.util.function.Function;

/** Paged envelope of list responses. */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <S, T> PageResponse<T> of(PagedResult<S> result, Function<S, T> mapper) {
        return new PageResponse<>(
                result.content().stream().map(mapper).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }
}
