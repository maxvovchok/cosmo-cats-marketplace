package com.cosmocats.marketplace.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.cosmocats.marketplace.support.PostgresTestcontainersConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** The schema Liquibase creates: tags, sequences, indexes and constraints; Hibernate only validates it. */
@DataJpaTest
@Import(PostgresTestcontainersConfig.class)
class LiquibaseMigrationIT {

    @Autowired
    private JdbcTemplate jdbc;

    private List<String> names(String sql) {
        return jdbc.queryForList(sql, String.class);
    }

    @Test
    void changelogIsTagged() {
        assertThat(names("SELECT tag FROM databasechangelog WHERE tag IS NOT NULL ORDER BY orderexecuted")).containsExactly("1.0.0", "1.1.0");
    }

    @Test
    void demoDataIsNotLoadedWithoutDemoContext() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM product", Integer.class)).isZero();
        assertThat(names("SELECT name FROM category ORDER BY name")).containsExactly("Food", "Spaceship equipment", "Toys");
    }

    @Test
    void everyTableHasItsSequence() {
        assertThat(names("SELECT sequence_name FROM information_schema.sequences"))
                .contains("category_seq", "product_seq", "cosmo_cat_seq", "orders_seq", "order_item_seq");
    }

    @Test
    void indexesAndConstraintsExist() {
        assertThat(names("SELECT indexname FROM pg_indexes WHERE schemaname = 'public'"))
                .contains("uq_product_category_name", "idx_product_name", "idx_product_category_id",
                        "idx_orders_customer_id", "idx_order_item_product_id", "uq_cosmo_cat_email", "uq_orders_order_number");
        assertThat(names("SELECT conname FROM pg_constraint WHERE contype = 'c'"))
                .contains("ck_product_price_positive", "ck_product_stock_not_negative", "ck_orders_status", "ck_order_item_quantity_positive");
    }
}
