package com.cosmocats.marketplace.infrastructure.persistence;

import com.cosmocats.marketplace.application.report.PopularProduct;
import com.cosmocats.marketplace.application.report.ProductReportRepository;
import com.cosmocats.marketplace.domain.order.OrderStatus;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaProductReportRepository implements ProductReportRepository {

    private final OrderJpaRepository orderJpaRepository;

    @Override
    public List<PopularProduct> findMostOrdered(Instant since, int limit) {
        return orderJpaRepository.findMostOrdered(since, OrderStatus.CANCELLED, PageRequest.of(0, limit)).stream()
                .map(view -> new PopularProduct(
                        view.getProductId(), view.getProductName(), view.getTotalQuantity(), view.getOrderCount()))
                .toList();
    }
}
