package com.cosmocats.marketplace.security;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cosmocats.marketplace.application.category.CategoryService;
import com.cosmocats.marketplace.support.DatabaseCleaner;
import com.cosmocats.marketplace.support.PostgresTestcontainersConfig;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Real RS256 tokens against the real decoder: the identity provider's JWKS is served by WireMock,
 * signed with a key generated for this test run.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainersConfig.class)
class JwtSecurityIT {

    private static final String ISSUER = "https://id.cosmo-cats.test";
    private static final String AUDIENCE = "cosmo-cats-marketplace";

    @RegisterExtension
    static WireMockExtension identityProvider = WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

    private static RSAKey signingKey;
    private static RSAKey strangerKey;

    @DynamicPropertySource
    static void securityProperties(DynamicPropertyRegistry registry) {
        registry.add("security.jwt.jwk-set-uri", () -> identityProvider.baseUrl() + "/.well-known/jwks.json");
        registry.add("security.jwt.issuer", () -> ISSUER);
    }

    @BeforeAll
    static void keys() throws Exception {
        signingKey = new RSAKeyGenerator(2048).keyID("test-key").generate();
        strangerKey = new RSAKeyGenerator(2048).keyID("test-key").generate();
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private CategoryService categoryService;

    @BeforeEach
    void setUp() {
        DatabaseCleaner.clean(jdbc);
        identityProvider.stubFor(get("/.well-known/jwks.json").willReturn(okJson(new JWKSet(signingKey.toPublicJWK()).toString())));
    }

    private static String token(RSAKey key, UnaryOperator<JWTClaimsSet.Builder> claims) throws Exception {
        Instant now = Instant.now();
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                .issuer(ISSUER).audience(AUDIENCE).subject("luna@cosmo-cats.space")
                .claim("roles", List.of("ADMIN"))
                .issueTime(Date.from(now)).expirationTime(Date.from(now.plusSeconds(600)));
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), claims.apply(builder).build());
        jwt.sign(new RSASSASigner(key));
        return jwt.serialize();
    }

    private static String token(UnaryOperator<JWTClaimsSet.Builder> claims) throws Exception {
        return token(signingKey, claims);
    }

    private MockHttpServletRequestBuilderAlias createCategory(String token) {
        return new MockHttpServletRequestBuilderAlias(post("/api/v1/categories")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Drinks\"}"));
    }

    /** Small alias so the tests read as "create a category with this token". */
    private record MockHttpServletRequestBuilderAlias(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder builder) {
    }

    @Test
    void adminTokenMayChangeTheCatalogue() throws Exception {
        mockMvc.perform(createCategory(token(c -> c)).builder()).andExpect(status().isCreated());
    }

    @Test
    void userTokenIsStoppedByMethodSecurity() throws Exception {
        mockMvc.perform(createCategory(token(c -> c.claim("roles", List.of("USER")))).builder())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/forbidden"));
    }

    @Test
    void scopeNamedAdminDoesNotGiveTheRole() throws Exception {
        mockMvc.perform(createCategory(token(c -> c.claim("roles", List.of()).claim("scope", "ADMIN"))).builder())
                .andExpect(status().isForbidden());
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        String expired = token(c -> c.issueTime(Date.from(Instant.now().minusSeconds(7200)))
                .expirationTime(Date.from(Instant.now().minusSeconds(3600))));
        mockMvc.perform(createCategory(expired).builder()).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenWithoutExpiryIsRejected() throws Exception {
        mockMvc.perform(createCategory(token(c -> c.expirationTime(null))).builder()).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenOfAnotherIssuerIsRejected() throws Exception {
        mockMvc.perform(createCategory(token(c -> c.issuer("https://evil.example"))).builder()).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenForAnotherServiceIsRejected() throws Exception {
        mockMvc.perform(createCategory(token(c -> c.audience("cosmo-cats-delivery"))).builder()).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() throws Exception {
        mockMvc.perform(createCategory(token(strangerKey, c -> c)).builder()).andExpect(status().isUnauthorized());
    }

    @Test
    void apiKeyOpensTheReport() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/reports/popular-products").header("X-API-Key", "dev-committee-key"))
                .andExpect(status().isOk());
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/reports/popular-products").header("X-API-Key", "guess"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void methodSecurityHoldsEvenWithoutTheController() {
        assertThatThrownBy(() -> categoryService.createCategory("Sneaky")).isInstanceOf(AccessDeniedException.class);
    }
}
