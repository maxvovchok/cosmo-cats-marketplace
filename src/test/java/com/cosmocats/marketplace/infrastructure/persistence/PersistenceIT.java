package com.cosmocats.marketplace.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cosmocats.marketplace.application.report.PopularProduct;
import com.cosmocats.marketplace.domain.cat.CosmoCat;
import com.cosmocats.marketplace.domain.category.Category;
import com.cosmocats.marketplace.domain.order.Order;
import com.cosmocats.marketplace.domain.order.OrderItem;
import com.cosmocats.marketplace.domain.order.OrderStatus;
import com.cosmocats.marketplace.domain.product.Product;
import com.cosmocats.marketplace.support.PostgresTestcontainersConfig;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

/** Only the JPA part of the context, against PostgreSQL with the Liquibase schema. Every test is rolled back. */
@DataJpaTest
@Import({PostgresTestcontainersConfig.class, EntityMapper.class, JpaProductRepository.class, JpaCategoryRepository.class,
        JpaCosmoCatRepository.class, JpaOrderRepository.class, JpaProductReportRepository.class})
class PersistenceIT {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Autowired
    private JpaProductRepository products;

    @Autowired
    private JpaCategoryRepository categories;

    @Autowired
    private JpaCosmoCatRepository cats;

    @Autowired
    private JpaOrderRepository orders;

    @Autowired
    private JpaProductReportRepository report;

    @Autowired
    private EntityManager entityManager;

    private Long toys;
    private Long food;

    @BeforeEach
    void setUp() {
        toys = categories.findByNameIgnoreCase("toys").orElseThrow().getId();
        food = categories.findByNameIgnoreCase("Food").orElseThrow().getId();
        cats.save(CosmoCat.builder().name("Luna").homePlanet("Moon").email("luna@space.io").build());
    }

    private Product product(String name, Long categoryId, String price) {
        return products.save(Product.builder().id(UUID.randomUUID()).name(name).description("cosmic")
                .price(new BigDecimal(price)).stockQuantity(10).categoryId(categoryId).sellerEmail("s@space.io").build());
    }

    private Order order(Instant at, OrderStatus status, OrderItem... items) {
        Order order = Order.place("luna@space.io", List.of(items), at);
        if (status == OrderStatus.CANCELLED || status == OrderStatus.PAID) {
            order.changeStatus(status);
        }
        return orders.save(order);
    }

    private void clearPersistenceContext() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void productCrudAndPagingByName() {
        Product comet = product("comet Wand", toys, "7.25");
        product("Asteroid Ball", toys, "3.00");
        product("Moon Milk", food, "4.50");
        clearPersistenceContext();

        assertThat(products.findById(comet.getId())).contains(comet);
        assertThat(products.findPage(0, 2)).extracting(Product::getName).containsExactly("Asteroid Ball", "comet Wand");
        assertThat(products.findPage(1, 2)).extracting(Product::getName).containsExactly("Moon Milk");
        assertThat(products.count()).isEqualTo(3);
        assertThat(products.findByCategoryId(toys)).hasSize(2);
        assertThat(products.existsByCategoryId(food)).isTrue();
        assertThat(products.findByCategoryIdAndNameIgnoreCase(toys, "COMET WAND")).isPresent();

        Product updated = products.save(comet.toBuilder().price(new BigDecimal("8.00")).categoryId(food).build());
        clearPersistenceContext();
        assertThat(products.findById(comet.getId())).contains(updated);

        assertThat(products.deleteById(comet.getId())).isTrue();
        assertThat(products.deleteById(comet.getId())).isFalse();
    }

    @Test
    void productNameIsUniqueInsideCategoryIgnoringCase() {
        product("Star Yarn", toys, "1.00");
        product("Star Yarn", food, "1.00");

        assertThatThrownBy(() -> product("STAR YARN", toys, "1.00")).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void priceCheckHoldsInTheDatabase() {
        assertThatThrownBy(() -> product("Free Star", toys, "0.00")).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void categoryCrud() {
        Category drinks = categories.save(Category.builder().name("Drinks").build());
        Category renamed = categories.save(drinks.toBuilder().name("Cosmic drinks").build());

        assertThat(renamed.getId()).isEqualTo(drinks.getId());
        assertThat(categories.findAll()).extracting(Category::getName).contains("Cosmic drinks", "Toys");
        assertThat(categories.findById(null)).isEmpty();
        assertThat(categories.deleteById(drinks.getId())).isTrue();
        assertThat(categories.deleteById(drinks.getId())).isFalse();
    }

    @Test
    void categoryWithProductsCannotBeDeletedByForeignKey() {
        product("Star Yarn", toys, "1.00");
        clearPersistenceContext();

        assertThatThrownBy(() -> categories.deleteById(toys)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void cosmoCatIsFoundByEmailIgnoringCase() {
        CosmoCat updated = cats.save(CosmoCat.builder().name("Luna II").homePlanet("Moon").email("luna@space.io").build());

        assertThat(cats.findAll()).hasSize(1);
        assertThat(updated.getName()).isEqualTo("Luna II");
        assertThat(cats.findByEmail("LUNA@space.io")).isPresent();
    }

    @Test
    void orderIsStoredAndLoadedByNaturalId() {
        Product yarn = product("Star Yarn", toys, "12.99");
        Order placed = order(NOW, OrderStatus.CREATED, new OrderItem(yarn.getId(), 2, yarn.getPrice()));
        clearPersistenceContext();

        Order loaded = orders.findByOrderNumber(placed.getId()).orElseThrow();
        assertThat(loaded.getItems()).containsExactly(new OrderItem(yarn.getId(), 2, new BigDecimal("12.99")));
        assertThat(loaded.getCustomerEmail()).isEqualTo("luna@space.io");
        assertThat(loaded.total()).isEqualByComparingTo("25.98");

        loaded.changeStatus(OrderStatus.PAID);
        orders.save(loaded);
        clearPersistenceContext();
        assertThat(orders.findByOrderNumber(placed.getId())).hasValueSatisfying(o -> assertThat(o.getStatus()).isEqualTo(OrderStatus.PAID));
        assertThat(orders.findPage(0, 10)).hasSize(1);
        assertThat(orders.count()).isEqualTo(1);

        assertThat(orders.deleteByOrderNumber(placed.getId())).isTrue();
        assertThat(orders.findByOrderNumber(placed.getId())).isEmpty();
        assertThat(orders.deleteByOrderNumber(placed.getId())).isFalse();
    }

    @Test
    void priceSnapshotDoesNotFollowCatalogPrice() {
        Product yarn = product("Star Yarn", toys, "12.99");
        Order placed = order(NOW, OrderStatus.CREATED, new OrderItem(yarn.getId(), 1, yarn.getPrice()));
        products.save(yarn.toBuilder().price(new BigDecimal("99.00")).build());
        clearPersistenceContext();

        assertThat(orders.findByOrderNumber(placed.getId()).orElseThrow().total()).isEqualByComparingTo("12.99");
    }

    @Test
    void popularProductsReportCountsQuantitiesSkipsCancelledAndOldOrders() {
        Product yarn = product("Star Yarn", toys, "12.99");
        Product milk = product("Moon Milk", food, "4.50");
        Product wand = product("Comet Wand", toys, "7.25");
        order(NOW, OrderStatus.CREATED, new OrderItem(yarn.getId(), 1, yarn.getPrice()), new OrderItem(milk.getId(), 5, milk.getPrice()));
        order(NOW, OrderStatus.PAID, new OrderItem(yarn.getId(), 2, yarn.getPrice()));
        order(NOW, OrderStatus.CANCELLED, new OrderItem(wand.getId(), 50, wand.getPrice()));
        order(NOW.minusSeconds(86_400 * 30), OrderStatus.PAID, new OrderItem(wand.getId(), 40, wand.getPrice()));
        clearPersistenceContext();

        List<PopularProduct> lines = report.findMostOrdered(NOW.minusSeconds(3600), 10);

        assertThat(lines).extracting(PopularProduct::productName).containsExactly("Moon Milk", "Star Yarn");
        assertThat(lines.get(1).totalQuantity()).isEqualTo(3);
        assertThat(lines.get(1).orderCount()).isEqualTo(2);
        assertThat(report.findMostOrdered(Instant.EPOCH, 1)).extracting(PopularProduct::productName).containsExactly("Comet Wand");
    }
}
