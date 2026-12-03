package com.cosmocats.marketplace.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cosmocats.marketplace.support.PostgresTestcontainersConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Its own context on purpose: once the keys are fetched they are cached, so a provider that goes down later
 * is not noticed (which is what we want). Here the provider is unreachable from the start.
 */
@SpringBootTest(properties = "security.jwt.jwk-set-uri=http://127.0.0.1:9/.well-known/jwks.json")
@AutoConfigureMockMvc
@Import(PostgresTestcontainersConfig.class)
class IdentityProviderDownIT {

    /** Any well-formed RS256 token: the signature can't be checked without the keys anyway. */
    private static final String TOKEN = "eyJhbGciOiJSUzI1NiIsImtpZCI6ImsxIn0.eyJzdWIiOiJsdW5hIn0.c2lnbmF0dXJl";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void unreachableIdentityProviderIs503NotA401() throws Exception {
        mockMvc.perform(get("/api/v1/products").header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/authentication-unavailable"));
    }
}
