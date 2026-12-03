package com.cosmocats.marketplace.infrastructure.persistence;

import com.cosmocats.marketplace.domain.order.OrderStatus;
import com.cosmocats.marketplace.infrastructure.persistence.entity.OrderEntity;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderJpaRepository extends JpaRepository<OrderEntity, Long>, OrderNaturalIdRepository {

    /** JPQL (not native): WHERE + GROUP BY + ORDER BY into a projection. */
    @Query("""
            select p.reference as productId,
                   p.name as productName,
                   sum(i.quantity) as totalQuantity,
                   count(distinct o.id) as orderCount
            from OrderItemEntity i
                join i.order o
                join i.product p
            where o.status <> :excludedStatus
              and o.createdAt >= :since
            group by p.reference, p.name
            order by sum(i.quantity) desc, p.name asc
            """)
    List<PopularProductView> findMostOrdered(
            @Param("since") Instant since, @Param("excludedStatus") OrderStatus excludedStatus, Pageable pageable);
}
