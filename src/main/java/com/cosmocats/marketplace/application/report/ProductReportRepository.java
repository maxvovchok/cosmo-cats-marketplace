package com.cosmocats.marketplace.application.report;

import java.time.Instant;
import java.util.List;

/** Read-only port for reports. */
public interface ProductReportRepository {

    /** Products ordered most often since the given moment; cancelled orders do not count. */
    List<PopularProduct> findMostOrdered(Instant since, int limit);
}
