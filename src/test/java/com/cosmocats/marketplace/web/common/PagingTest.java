package com.cosmocats.marketplace.web.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.cosmocats.marketplace.application.product.PagedResult;
import java.util.List;
import org.junit.jupiter.api.Test;

class PagingTest {

    @Test
    void pageQueryUsesDefaultsForMissingValues() {
        PageQuery query = new PageQuery(null, null);

        assertThat(query.pageOrDefault()).isZero();
        assertThat(query.sizeOrDefault()).isEqualTo(PageQuery.DEFAULT_SIZE);
    }

    @Test
    void pageQueryKeepsGivenValues() {
        PageQuery query = new PageQuery(3, 7);

        assertThat(query.pageOrDefault()).isEqualTo(3);
        assertThat(query.sizeOrDefault()).isEqualTo(7);
    }

    @Test
    void pageResponseMapsContentAndCountsPages() {
        PageResponse<String> response = PageResponse.of(new PagedResult<>(List.of(1, 2), 0, 2, 5), String::valueOf);

        assertThat(response.content()).containsExactly("1", "2");
        assertThat(response.totalElements()).isEqualTo(5);
        assertThat(response.totalPages()).isEqualTo(3);
    }

    @Test
    void zeroSizeHasZeroPages() {
        assertThat(new PagedResult<>(List.of(), 0, 0, 5).totalPages()).isZero();
    }
}
