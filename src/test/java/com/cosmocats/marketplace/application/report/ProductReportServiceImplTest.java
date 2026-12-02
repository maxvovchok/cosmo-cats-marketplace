package com.cosmocats.marketplace.application.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductReportServiceImplTest {

    @Mock
    private ProductReportRepository productReportRepository;

    @InjectMocks
    private ProductReportServiceImpl reportService;

    @Test
    void delegatesToReportQuery() {
        PopularProduct line = new PopularProduct(UUID.randomUUID(), "Star Yarn", 7, 3);
        when(productReportRepository.findMostOrdered(Instant.EPOCH, 5)).thenReturn(List.of(line));

        assertThat(reportService.getPopularProducts(Instant.EPOCH, 5)).containsExactly(line);
    }
}
