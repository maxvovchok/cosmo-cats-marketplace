package com.cosmocats.marketplace.web.product;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cosmocats.marketplace.support.DatabaseCleaner;
import com.cosmocats.marketplace.support.PostgresTestcontainersConfig;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** The whole application: controller → services → PostgreSQL in Testcontainers, exchange service stubbed by WireMock. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainersConfig.class)
@ActiveProfiles("no-auth")
class ProductApiIT {

    private static final String PRODUCTS = "/api/v1/products";

    @RegisterExtension
    static WireMockExtension exchange = WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

    @DynamicPropertySource
    static void exchangeRateProperties(DynamicPropertyRegistry registry) {
        registry.add("exchange-rate.base-url", exchange::baseUrl);
        registry.add("exchange-rate.read-timeout", () -> "200ms");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    private long toys;
    private long food;

    @BeforeEach
    void cleanDatabase() {
        DatabaseCleaner.clean(jdbc);
        toys = DatabaseCleaner.categoryId(jdbc, "Toys");
        food = DatabaseCleaner.categoryId(jdbc, "Food");
    }

    private String create(String name, String price, long categoryId) throws Exception {
        String body = """
                {"name":"%s","description":"cosmic","price":%s,"stockQuantity":5,"categoryId":%d,"sellerEmail":"cat@space.io"}
                """.formatted(name, price, categoryId);
        String response = mockMvc.perform(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    @Test
    void fullCrudThroughAllLayers() throws Exception {
        String id = create("Comet Yarn", "12.99", toys);

        mockMvc.perform(get(PRODUCTS + "/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Comet Yarn"));

        mockMvc.perform(put(PRODUCTS + "/{id}", id).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Comet Yarn XL","price":15.00,"stockQuantity":3,"categoryId":%d,"sellerEmail":"cat@space.io"}
                        """.formatted(toys)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(15.00));

        mockMvc.perform(delete(PRODUCTS + "/{id}", id)).andExpect(status().isNoContent());
        mockMvc.perform(get(PRODUCTS + "/{id}", id)).andExpect(status().isNotFound());
        mockMvc.perform(delete(PRODUCTS + "/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void walksAllPagesInStableOrder() throws Exception {
        create("Star Milk", "4.50", food);
        create("Asteroid Ball", "3.00", toys);
        create("Moon Cheese", "9.10", food);

        mockMvc.perform(get(PRODUCTS).param("page", "0").param("size", "2"))
                .andExpect(jsonPath("$.content[*].name").value(contains("Asteroid Ball", "Moon Cheese")))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
        mockMvc.perform(get(PRODUCTS).param("page", "1").param("size", "2"))
                .andExpect(jsonPath("$.content[*].name").value(contains("Star Milk")));
    }

    @Test
    void duplicateNameInSameCategoryIsConflictButOtherCategoryIsFine() throws Exception {
        create("Galaxy Treat", "2.00", food);

        mockMvc.perform(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"galaxy treat","price":2.00,"stockQuantity":1,"categoryId":%d,"sellerEmail":"cat@space.io"}
                        """.formatted(food)))
                .andExpect(status().isConflict());
        create("Galaxy Treat", "2.00", toys);
    }

    @Test
    void updateDoesNotCreateMissingProduct() throws Exception {
        mockMvc.perform(put(PRODUCTS + "/{id}", "00000000-0000-0000-0000-000000000001").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Star Ghost","price":1.00,"stockQuantity":1,"categoryId":%d,"sellerEmail":"cat@space.io"}
                        """.formatted(toys)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(PRODUCTS)).andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void unknownCategoryIsUnprocessable() throws Exception {
        mockMvc.perform(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Star Box","price":1.00,"stockQuantity":1,"categoryId":77,"sellerEmail":"cat@space.io"}
                        """))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void priceUsesExchangeService() throws Exception {
        String id = create("Nebula Catnip", "10.00", food);
        exchange.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlEqualTo("/api/v1/rates/USD/UAH"))
                .willReturn(okJson("{\"base\":\"USD\",\"target\":\"UAH\",\"rate\":41.35}")));

        mockMvc.perform(get(PRODUCTS + "/{id}/price", id).param("currency", "UAH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(413.50));
    }

    @Test
    void priceIsUnavailableWhenExchangeServiceIsDown() throws Exception {
        String id = create("Nebula Catnip", "10.00", food);
        exchange.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlEqualTo("/api/v1/rates/USD/EUR"))
                .willReturn(aResponse().withStatus(503)));

        mockMvc.perform(get(PRODUCTS + "/{id}/price", id).param("currency", "EUR"))
                .andExpect(status().isServiceUnavailable());
    }
}
