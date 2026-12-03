package com.cosmocats.marketplace.security.apikey;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Checks the API key header. A missing, unknown or oversized key is answered with 401 before the request goes further.
 * Not a Spring bean on purpose: Boot would also register it as a servlet filter for every request.
 */
@Slf4j
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    private static final int MAX_KEY_LENGTH = 256;

    private final String header;
    private final Map<String, byte[]> keyHashes;
    private final AuthenticationEntryPoint entryPoint;

    public ApiKeyAuthenticationFilter(ApiKeyProperties properties, AuthenticationEntryPoint entryPoint) {
        this.header = properties.header();
        this.keyHashes = properties.clients().entrySet().stream()
                .collect(java.util.stream.Collectors.toUnmodifiableMap(Map.Entry::getKey, e -> HexFormat.of().parseHex(e.getValue())));
        this.entryPoint = entryPoint;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String key = request.getHeader(header);
        Optional<String> client = key == null || key.isBlank() || key.length() > MAX_KEY_LENGTH ? Optional.empty() : findClient(key);
        if (client.isEmpty()) {
            log.info("Rejected request to {} with a missing or unknown API key", request.getRequestURI());
            SecurityContextHolder.clearContext();
            entryPoint.commence(request, response, new BadCredentialsException("Missing or invalid API key"));
            return;
        }
        SecurityContextHolder.getContext().setAuthentication(new ApiKeyAuthentication(client.get()));
        chain.doFilter(request, response);
    }

    /** Hashes are compared in constant time, so the response time says nothing about how close a guess was. */
    private Optional<String> findClient(String key) {
        byte[] hash = sha256(key);
        return keyHashes.entrySet().stream()
                .filter(entry -> MessageDigest.isEqual(entry.getValue(), hash))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is always available in the JDK", e);
        }
    }
}
