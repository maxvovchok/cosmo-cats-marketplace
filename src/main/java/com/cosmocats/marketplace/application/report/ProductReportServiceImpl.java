package com.cosmocats.marketplace.application.report;

import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductReportServiceImpl implements ProductReportService {

    private final ProductReportRepository productReportRepository;

    @Override
    @PreAuthorize("hasAnyRole('REPORTS', 'ADMIN')")
    public List<PopularProduct> getPopularProducts(Instant since, int limit) {
        return productReportRepository.findMostOrdered(since, limit);
    }
}
