package com.cosmocats.marketplace.web.order;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cosmocats.marketplace.support.DatabaseCleaner;
import com.cosmocats.marketplace.support.PostgresTestcontainersConfig;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Orders, categories and the report through the whole application and PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainersConfig.class)
@ActiveProfiles("no-auth")
class OrderApiIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    private long toys;

    @BeforeEach
    void cleanDatabase() {
        DatabaseCleaner.clean(jdbc);
        toys = DatabaseCleaner.categoryId(jdbc, "Toys");
    }

    private String product(String name, int stock) throws Exception {
        String response = mockMvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"%s","price":10.00,"stockQuantity":%d,"categoryId":%d,"sellerEmail":"s@space.io"}
                        """.formatted(name, stock, toys)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private int stockOf(String productId) throws Exception {
        String response = mockMvc.perform(get("/api/v1/products/{id}", productId)).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.stockQuantity");
    }

    private String order(String... productAndQuantity) throws Exception {
        StringBuilder items = new StringBuilder();
        for (int i = 0; i < productAndQuantity.length; i += 2) {
            items.append(i == 0 ? "" : ",").append("{\"productId\":\"%s\",\"quantity\":%s}".formatted(productAndQuantity[i], productAndQuantity[i + 1]));
        }
        return "{\"customerEmail\":\"luna@space.io\",\"items\":[" + items + "]}";
    }

    @Test
    void failedSecondLineRollsBackStockTakenForTheFirst() throws Exception {
        String yarn = product("Star Yarn", 5);
        String wand = product("Comet Wand", 1);

        mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(order(yarn, "3", wand, "2")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/insufficient-stock"));

        org.assertj.core.api.Assertions.assertThat(stockOf(yarn)).isEqualTo(5);
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject("SELECT count(*) FROM orders", Integer.class)).isZero();
    }

    @Test
    void orderLifecycleByOrderNumberAndReport() throws Exception {
        String yarn = product("Star Yarn", 5);
        String response = mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(order(yarn, "2")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String number = JsonPath.read(response, "$.orderNumber");
        org.assertj.core.api.Assertions.assertThat(stockOf(yarn)).isEqualTo(3);

        mockMvc.perform(get("/api/v1/orders/{n}", number)).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(20.00));
        mockMvc.perform(get("/api/v1/reports/popular-products"))
                .andExpect(jsonPath("$[0].productName").value("Star Yarn"))
                .andExpect(jsonPath("$[0].totalQuantity").value(2));

        mockMvc.perform(put("/api/v1/orders/{n}/status", number).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        org.assertj.core.api.Assertions.assertThat(stockOf(yarn)).isEqualTo(5);
        mockMvc.perform(get("/api/v1/reports/popular-products")).andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(delete("/api/v1/orders/{n}", number)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/orders/{n}", number)).andExpect(status().isNotFound());
    }

    @Test
    void productWithOrdersCannotBeDeleted() throws Exception {
        String yarn = product("Star Yarn", 5);
        mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(order(yarn, "1"))).andExpect(status().isCreated());

        mockMvc.perform(delete("/api/v1/products/{id}", yarn))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/conflict"));
    }

    @Test
    void categoryCrudAndInUse() throws Exception {
        String response = mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Drinks\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Integer drinks = JsonPath.read(response, "$.id");

        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"drinks\"}"))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/api/v1/categories/{id}", drinks)).andExpect(status().isNoContent());

        product("Star Yarn", 1);
        mockMvc.perform(delete("/api/v1/categories/{id}", toys))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/category-in-use"));
    }
}
