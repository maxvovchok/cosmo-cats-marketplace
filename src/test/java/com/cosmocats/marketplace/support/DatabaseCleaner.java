package com.cosmocats.marketplace.support;

import org.springframework.jdbc.core.JdbcTemplate;

/** Removes test data between tests and keeps the reference categories created by Liquibase. */
public final class DatabaseCleaner {

    private DatabaseCleaner() {
    }

    public static void clean(JdbcTemplate jdbc) {
        jdbc.execute("TRUNCATE order_item, orders, product, cosmo_cat RESTART IDENTITY CASCADE");
        jdbc.update("DELETE FROM category WHERE name NOT IN ('Toys', 'Food', 'Spaceship equipment')");
    }

    public static long categoryId(JdbcTemplate jdbc, String name) {
        return jdbc.queryForObject("SELECT id FROM category WHERE name = ?", Long.class, name);
    }
}
