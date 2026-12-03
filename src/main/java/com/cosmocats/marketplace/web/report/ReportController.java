package com.cosmocats.marketplace.web.report;

import com.cosmocats.marketplace.application.report.ProductReportService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Reports for the Intergalactic Committee. */
@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ProductReportService productReportService;

    @GetMapping("/popular-products")
    public List<PopularProductResponseDto> getPopularProducts(
            @RequestParam(required = false) Instant since,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {
        return productReportService.getPopularProducts(since == null ? Instant.EPOCH : since, limit).stream()
                .map(p -> new PopularProductResponseDto(p.productId(), p.productName(), p.totalQuantity(), p.orderCount()))
                .toList();
    }
}
