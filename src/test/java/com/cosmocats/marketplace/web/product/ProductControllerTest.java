package com.cosmocats.marketplace.web.product;

import static com.cosmocats.marketplace.support.TestProducts.starYarn;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cosmocats.marketplace.application.exception.CategoryNotFoundException;
import com.cosmocats.marketplace.application.exception.ExchangeRateInvalidResponseException;
import com.cosmocats.marketplace.application.exception.ExchangeRateUnavailableException;
import com.cosmocats.marketplace.application.exception.ProductAlreadyExistsException;
import com.cosmocats.marketplace.application.exception.ProductNotFoundException;
import com.cosmocats.marketplace.application.exception.UnsupportedCurrencyException;
import com.cosmocats.marketplace.application.pricing.ProductPrice;
import com.cosmocats.marketplace.application.pricing.ProductPriceService;
import com.cosmocats.marketplace.application.product.PagedResult;
import com.cosmocats.marketplace.application.product.ProductService;
import com.cosmocats.marketplace.domain.product.Product;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import com.cosmocats.marketplace.support.WebSecurityTestConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@WebMvcTest(ProductController.class)
@Import({ProductMapperImpl.class, WebSecurityTestConfig.class})
@WithMockUser(roles = "ADMIN")
class ProductControllerTest {

    private static final String PRODUCTS = "/api/v1/products";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private ProductPriceService productPriceService;

    private final Product yarn = starYarn();

    private static Map<String, Object> validBody() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", "Star Yarn");
        body.put("description", "Floats in zero gravity");
        body.put("price", 12.99);
        body.put("stockQuantity", 10);
        body.put("categoryId", 1);
        body.put("sellerEmail", "seller@cosmo-cats.space");
        return body;
    }

    private static String json(Map<String, Object> body) {
        return JSON.writeValueAsString(body);
    }

    private static String bodyWith(String field, Object value) {
        Map<String, Object> body = validBody();
        body.put(field, value);
        return json(body);
    }

    // ---------- list

    @Test
    void listUsesDefaultPaging() throws Exception {
        when(productService.getProducts(0, 20)).thenReturn(new PagedResult<>(List.of(yarn), 0, 20, 1));

        mockMvc.perform(get(PRODUCTS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Star Yarn"))
                .andExpect(jsonPath("$.content[0].price").value(12.99))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void listPassesPageAndSize() throws Exception {
        when(productService.getProducts(2, 100)).thenReturn(new PagedResult<>(List.of(), 2, 100, 0));

        mockMvc.perform(get(PRODUCTS).param("page", "2").param("size", "100"))
                .andExpect(status().isOk());

        verify(productService).getProducts(2, 100);
    }

    @ParameterizedTest
    @MethodSource("invalidPaging")
    void listRejectsInvalidPaging(String param, String value) throws Exception {
        mockMvc.perform(get(PRODUCTS).param(param, value))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/validation"))
                .andExpect(jsonPath("$.errors[0].field").value(param));
        verifyNoInteractions(productService);
    }

    static Stream<Arguments> invalidPaging() {
        return Stream.of(
                Arguments.of("page", "-1"), Arguments.of("page", "abc"), Arguments.of("page", "100001"),
                Arguments.of("size", "0"), Arguments.of("size", "101"), Arguments.of("size", "1.5"));
    }

    // ---------- get one

    @Test
    void getReturnsProduct() throws Exception {
        when(productService.getProduct(yarn.getId())).thenReturn(yarn);

        mockMvc.perform(get(PRODUCTS + "/{id}", yarn.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(yarn.getId().toString()))
                .andExpect(jsonPath("$.categoryId").value(1))
                .andExpect(jsonPath("$.sellerEmail").value("seller@cosmo-cats.space"));
    }

    @Test
    void getMissingProductIs404Problem() throws Exception {
        UUID id = UUID.randomUUID();
        when(productService.getProduct(id)).thenThrow(new ProductNotFoundException(id));

        mockMvc.perform(get(PRODUCTS + "/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/product-not-found"))
                .andExpect(jsonPath("$.title").value("Product not found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.instance").value(PRODUCTS + "/" + id));
    }

    @Test
    void invalidIdIs400() throws Exception {
        mockMvc.perform(get(PRODUCTS + "/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("id"));
    }

    // ---------- create

    @Test
    void createReturns201WithLocation() throws Exception {
        when(productService.createProduct(any())).thenReturn(yarn);

        mockMvc.perform(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content(json(validBody())))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith(PRODUCTS + "/" + yarn.getId())))
                .andExpect(jsonPath("$.id").value(yarn.getId().toString()));
    }

    @Test
    void createIgnoresClientId() throws Exception {
        when(productService.createProduct(any())).thenReturn(yarn);
        Map<String, Object> body = validBody();
        body.put("id", UUID.randomUUID().toString());

        mockMvc.perform(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isCreated());

        verify(productService).createProduct(eq(yarn.toBuilder().id(null).build()));
    }

    @ParameterizedTest
    @MethodSource("boundaryValues")
    void createAcceptsBoundaryValues(String field, Object value) throws Exception {
        when(productService.createProduct(any())).thenReturn(yarn);

        mockMvc.perform(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content(bodyWith(field, value)))
                .andExpect(status().isCreated());
    }

    static Stream<Arguments> boundaryValues() {
        return Stream.of(
                Arguments.of("name", "Sun star"),
                Arguments.of("name", "star"),
                Arguments.of("name", "star" + "x".repeat(96)),
                Arguments.of("description", null),
                Arguments.of("description", "d".repeat(500)),
                Arguments.of("price", 0.01),
                Arguments.of("price", 9_999_999_999.99),
                Arguments.of("stockQuantity", 0),
                Arguments.of("stockQuantity", 1_000_000));
    }

    @ParameterizedTest
    @MethodSource("invalidValues")
    void createRejectsInvalidField(String field, Object value) throws Exception {
        mockMvc.perform(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content(bodyWith(field, value)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/validation"))
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.detail", containsString("'" + field + "'")))
                .andExpect(jsonPath("$.errors[*].field", org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is(field))));
        verifyNoInteractions(productService);
    }

    static Stream<Arguments> invalidValues() {
        return Stream.of(
                Arguments.of("name", null),
                Arguments.of("name", " "),
                Arguments.of("name", "Ordinary Fish"),
                Arguments.of("name", "st"),
                Arguments.of("name", "star" + "x".repeat(97)),
                Arguments.of("description", "d".repeat(501)),
                Arguments.of("price", null),
                Arguments.of("price", 0),
                Arguments.of("price", -5),
                Arguments.of("price", 1.999),
                Arguments.of("stockQuantity", null),
                Arguments.of("stockQuantity", -1),
                Arguments.of("stockQuantity", 1_000_001),
                Arguments.of("categoryId", null),
                Arguments.of("categoryId", 0),
                Arguments.of("sellerEmail", null),
                Arguments.of("sellerEmail", "not-an-email"));
    }

    @Test
    void severalErrorsComeSortedByField() throws Exception {
        Map<String, Object> body = validBody();
        body.put("sellerEmail", "bad");
        body.put("name", "Ordinary Fish");
        body.put("price", 0);

        mockMvc.perform(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(org.hamcrest.Matchers.contains("name", "price", "sellerEmail")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"name\": ", "[]", ""})
    void brokenJsonIsMalformedRequest(String body) throws Exception {
        mockMvc.perform(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/malformed-request"));
        verifyNoInteractions(productService);
    }

    @ParameterizedTest
    @MethodSource("wrongTypes")
    void wrongValueTypeNamesTheField(String field, Object value) throws Exception {
        mockMvc.perform(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content(bodyWith(field, value)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/malformed-request"))
                .andExpect(jsonPath("$.detail").value("Field '" + field + "' has a value of the wrong type"));
        verifyNoInteractions(productService);
    }

    static Stream<Arguments> wrongTypes() {
        return Stream.of(
                Arguments.of("price", "abc"),
                Arguments.of("stockQuantity", 2.7),
                Arguments.of("categoryId", "toys"),
                Arguments.of("name", List.of("star")));
    }

    @Test
    void duplicateNameIs409() throws Exception {
        when(productService.createProduct(any())).thenThrow(new ProductAlreadyExistsException("Star Yarn", 1L));

        mockMvc.perform(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content(json(validBody())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/product-already-exists"));
    }

    @Test
    void unknownCategoryIs422() throws Exception {
        when(productService.createProduct(any())).thenThrow(new CategoryNotFoundException(9L));

        mockMvc.perform(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content(json(validBody())))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/category-not-found"));
    }

    // ---------- update / delete

    @Test
    void updateReturnsUpdatedProduct() throws Exception {
        when(productService.updateProduct(eq(yarn.getId()), any())).thenReturn(yarn);

        mockMvc.perform(put(PRODUCTS + "/{id}", yarn.getId()).contentType(MediaType.APPLICATION_JSON).content(json(validBody())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Star Yarn"));
    }

    @Test
    void updateMissingProductIs404() throws Exception {
        UUID id = UUID.randomUUID();
        when(productService.updateProduct(eq(id), any())).thenThrow(new ProductNotFoundException(id));

        mockMvc.perform(put(PRODUCTS + "/{id}", id).contentType(MediaType.APPLICATION_JSON).content(json(validBody())))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateValidatesBody() throws Exception {
        mockMvc.perform(put(PRODUCTS + "/{id}", yarn.getId()).contentType(MediaType.APPLICATION_JSON).content(bodyWith("price", -1)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(productService);
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete(PRODUCTS + "/{id}", yarn.getId()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(productService).deleteProduct(yarn.getId());
    }

    @Test
    void deleteMissingProductIs404() throws Exception {
        UUID id = UUID.randomUUID();
        doThrow(new ProductNotFoundException(id)).when(productService).deleteProduct(id);

        mockMvc.perform(delete(PRODUCTS + "/{id}", id)).andExpect(status().isNotFound());
    }

    // ---------- price

    @Test
    void priceInOtherCurrency() throws Exception {
        when(productPriceService.getPrice(yarn.getId(), "EUR"))
                .thenReturn(new ProductPrice(yarn.getId(), "EUR", new BigDecimal("11.95"), new BigDecimal("0.92")));

        mockMvc.perform(get(PRODUCTS + "/{id}/price", yarn.getId()).param("currency", "EUR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currency").value("EUR"))
                .andExpect(jsonPath("$.price").value(11.95))
                .andExpect(jsonPath("$.rate").value(0.92));
    }

    @ParameterizedTest
    @ValueSource(strings = {"eur", "EURO", "E1R", ""})
    void priceRejectsMalformedCurrency(String currency) throws Exception {
        mockMvc.perform(get(PRODUCTS + "/{id}/price", yarn.getId()).param("currency", currency))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("currency"));
        verifyNoInteractions(productPriceService);
    }

    @Test
    void priceRequiresCurrency() throws Exception {
        mockMvc.perform(get(PRODUCTS + "/{id}/price", yarn.getId()))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @MethodSource("priceFailures")
    void priceFailuresMapToStatuses(RuntimeException failure, int status, String type) throws Exception {
        when(productPriceService.getPrice(yarn.getId(), "XYZ")).thenThrow(failure);

        mockMvc.perform(get(PRODUCTS + "/{id}/price", yarn.getId()).param("currency", "XYZ"))
                .andExpect(status().is(status))
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/" + type));
    }

    static Stream<Arguments> priceFailures() {
        return Stream.of(
                Arguments.of(new UnsupportedCurrencyException("XYZ"), 422, "unsupported-currency"),
                Arguments.of(new ExchangeRateUnavailableException("down", null), 503, "exchange-rate-unavailable"),
                Arguments.of(new ExchangeRateInvalidResponseException("garbage"), 502, "exchange-rate-invalid-response"));
    }

    // ---------- unexpected

    @Test
    void unexpectedErrorIs500WithoutInternalDetails() throws Exception {
        when(productService.getProduct(yarn.getId())).thenThrow(new IllegalStateException("db password is hunter2"));

        mockMvc.perform(get(PRODUCTS + "/{id}", yarn.getId()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/internal"))
                .andExpect(content().string(not(containsString("hunter2"))));
    }
}
