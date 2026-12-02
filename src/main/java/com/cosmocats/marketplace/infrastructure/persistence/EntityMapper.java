package com.cosmocats.marketplace.infrastructure.persistence;

import com.cosmocats.marketplace.domain.cat.CosmoCat;
import com.cosmocats.marketplace.domain.category.Category;
import com.cosmocats.marketplace.domain.order.Order;
import com.cosmocats.marketplace.domain.order.OrderItem;
import com.cosmocats.marketplace.domain.product.Product;
import com.cosmocats.marketplace.infrastructure.persistence.entity.CategoryEntity;
import com.cosmocats.marketplace.infrastructure.persistence.entity.CosmoCatEntity;
import com.cosmocats.marketplace.infrastructure.persistence.entity.OrderEntity;
import com.cosmocats.marketplace.infrastructure.persistence.entity.ProductEntity;
import org.springframework.stereotype.Component;

/** Entities → domain objects. Must be called inside a transaction (lazy associations). */
@Component
public class EntityMapper {

    public Product toProduct(ProductEntity entity) {
        return Product.builder()
                .id(entity.getReference())
                .name(entity.getName())
                .description(entity.getDescription())
                .price(entity.getPrice())
                .stockQuantity(entity.getStockQuantity())
                .categoryId(entity.getCategory().getId())
                .sellerEmail(entity.getSellerEmail())
                .build();
    }

    public Category toCategory(CategoryEntity entity) {
        return Category.builder().id(entity.getId()).name(entity.getName()).build();
    }

    public CosmoCat toCosmoCat(CosmoCatEntity entity) {
        return CosmoCat.builder().name(entity.getName()).homePlanet(entity.getHomePlanet()).email(entity.getEmail()).build();
    }

    public Order toOrder(OrderEntity entity) {
        return Order.restore(
                entity.getOrderNumber(),
                entity.getCustomer().getEmail(),
                entity.getItems().stream()
                        .map(item -> new OrderItem(item.getProduct().getReference(), item.getQuantity(), item.getUnitPrice()))
                        .toList(),
                entity.getCreatedAt(),
                entity.getStatus());
    }
}
