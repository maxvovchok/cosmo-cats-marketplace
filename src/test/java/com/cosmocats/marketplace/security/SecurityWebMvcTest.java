package com.cosmocats.marketplace.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cosmocats.marketplace.application.pricing.ProductPriceService;
import com.cosmocats.marketplace.application.product.PagedResult;
import com.cosmocats.marketplace.application.product.ProductService;
import com.cosmocats.marketplace.support.WebSecurityTestConfig;
import com.cosmocats.marketplace.web.product.ProductController;
import com.cosmocats.marketplace.web.product.ProductMapperImpl;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** The filter chains in a web slice: who gets in, and in which format the rest is turned away. */
@WebMvcTest(ProductController.class)
@Import({ProductMapperImpl.class, WebSecurityTestConfig.class})
class SecurityWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private ProductPriceService productPriceService;

    @Test
    void requestWithoutTokenIs401Problem() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/unauthorized"));
        Mockito.verifyNoInteractions(productService);
    }

    @Test
    void requestWithJwtIsLetIn() throws Exception {
        Mockito.when(productService.getProducts(0, 20)).thenReturn(new PagedResult<>(List.of(), 0, 20, 0));

        mockMvc.perform(get("/api/v1/products").with(jwt().jwt(token -> token.claim("roles", List.of("USER")))))
                .andExpect(status().isOk());
    }

    @Test
    void writesNeedNoCsrfTokenBecauseTheApiIsStateless() throws Exception {
        mockMvc.perform(post("/api/v1/products").with(jwt()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void pathsOutsideTheApiAreClosed() throws Exception {
        mockMvc.perform(get("/actuator").with(jwt())).andExpect(status().isForbidden());
        mockMvc.perform(get("/actuator")).andExpect(status().isUnauthorized());
    }

    @Test
    void reportsDoNotAcceptJwt() throws Exception {
        mockMvc.perform(get("/api/v1/reports/popular-products").with(jwt()))
                .andExpect(status().isUnauthorized());
    }
}
