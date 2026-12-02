package com.cosmocats.marketplace.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import tools.jackson.databind.json.JsonMapper;

class SecurityProblemHandlerTest {

    private final SecurityProblemHandler handler = new SecurityProblemHandler(JsonMapper.builder().build());
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/products");
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    void badCredentialsAre401Problem() throws Exception {
        handler.commence(request, response, new BadCredentialsException("bad"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).isEqualTo("application/problem+json");
        assertThat(response.getHeader("WWW-Authenticate")).isEqualTo("Bearer");
        assertThat(response.getContentAsString()).contains("\"type\":\"https://cosmo-cats.market/errors/unauthorized\"", "\"instance\":\"/api/v1/products\"");
    }

    @Test
    void unreachableIdentityProviderIs503() throws Exception {
        handler.commence(request, response, new AuthenticationServiceException("JWKS down"));

        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(response.getContentAsString()).contains("authentication-unavailable").doesNotContain("JWKS down");
    }

    @Test
    void accessDeniedIs403Problem() throws Exception {
        handler.handle(request, response, new AccessDeniedException("no"));

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("\"type\":\"https://cosmo-cats.market/errors/forbidden\"");
    }
}
