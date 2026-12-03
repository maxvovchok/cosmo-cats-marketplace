package com.cosmocats.marketplace.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.cosmocats.marketplace.security.apikey.ApiKeyAuthentication;
import com.cosmocats.marketplace.security.apikey.ApiKeyAuthenticationFilter;
import com.cosmocats.marketplace.security.apikey.ApiKeyProperties;
import jakarta.servlet.FilterChain;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;

class ApiKeyAuthenticationFilterTest {

    /** SHA-256 of "dev-committee-key". */
    private static final String COMMITTEE_HASH = "d1c2408d8134416d13593727baf83c8e01d8c83f6ab87a4b25c875aed769e362";

    private final AuthenticationEntryPoint entryPoint = mock(AuthenticationEntryPoint.class);
    private final FilterChain chain = mock(FilterChain.class);
    private final ApiKeyAuthenticationFilter filter = new ApiKeyAuthenticationFilter(
            new ApiKeyProperties("X-API-Key", Map.of("intergalactic-committee", COMMITTEE_HASH)), entryPoint);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private MockHttpServletRequest requestWithKey(String key) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/reports/popular-products");
        if (key != null) {
            request.addHeader("X-API-Key", key);
        }
        return request;
    }

    @Test
    void validKeyAuthenticatesTheClientWithReportsRole() throws Exception {
        MockHttpServletRequest request = requestWithKey("dev-committee-key");

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        verify(chain).doFilter(any(), any());
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isInstanceOf(ApiKeyAuthentication.class);
        assertThat(authentication.getPrincipal()).isEqualTo("intergalactic-committee");
        assertThat(authentication.getCredentials()).isNull();
        assertThat(authentication.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_REPORTS");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "dev-committee-key ", "DEV-COMMITTEE-KEY", "wrong"})
    void missingOrUnknownKeyIsRejected(String key) throws Exception {
        filter.doFilter(requestWithKey(key), new MockHttpServletResponse(), chain);

        verify(chain, never()).doFilter(any(), any());
        verify(entryPoint).commence(any(), any(), any());
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void oversizedKeyIsRejectedWithoutHashing() throws Exception {
        filter.doFilter(requestWithKey("k".repeat(257)), new MockHttpServletResponse(), chain);

        verify(entryPoint).commence(any(), any(), any());
    }
}
