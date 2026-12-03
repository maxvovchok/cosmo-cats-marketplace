package com.cosmocats.marketplace.application.report;

import java.time.Instant;
import java.util.List;

public interface ProductReportService {

    List<PopularProduct> getPopularProducts(Instant since, int limit);
}
