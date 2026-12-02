package com.cosmocats.marketplace.web.cat;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cosmocats.marketplace.support.DatabaseCleaner;
import com.cosmocats.marketplace.support.PostgresTestcontainersConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** The toggles as they are configured in application.yml, and switched for another environment. */
class FeatureToggleIT {

    @Nested
    @SpringBootTest
    @Import(PostgresTestcontainersConfig.class)
    @ActiveProfiles("no-auth")
    @AutoConfigureMockMvc
    class WithApplicationYaml {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private JdbcTemplate jdbc;

        @BeforeEach
        void addCat() {
            DatabaseCleaner.clean(jdbc);
            jdbc.update("INSERT INTO cosmo_cat (id, name, home_planet, email) VALUES (nextval('cosmo_cat_seq'), 'Captain Whiskers', 'Mars', 'whiskers@cosmo-cats.space')");
        }

        @Test
        void cosmoCatsAreOn() throws Exception {
            mockMvc.perform(get("/api/v1/cosmo-cats"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].name").value("Captain Whiskers"));
        }

        @Test
        void kittyProductsAreOff() throws Exception {
            mockMvc.perform(get("/api/v1/kitty-products"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/feature-not-available"));
        }
    }

    @Nested
    @Import(PostgresTestcontainersConfig.class)
    @ActiveProfiles("no-auth")
    @SpringBootTest(properties = {"feature.cosmoCats.enabled=false", "feature.kitty-products.enabled=true"})
    @AutoConfigureMockMvc
    class WithSwitchedFlags {

        @Autowired
        private MockMvc mockMvc;

        @Test
        void cosmoCatsAreOff() throws Exception {
            mockMvc.perform(get("/api/v1/cosmo-cats")).andExpect(status().isNotFound());
        }

        @Test
        void kittyProductsAreOn() throws Exception {
            mockMvc.perform(get("/api/v1/kitty-products")).andExpect(status().isOk());
        }
    }
}
