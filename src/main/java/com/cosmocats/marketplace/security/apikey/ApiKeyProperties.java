package com.cosmocats.marketplace.security.apikey;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * API clients and the SHA-256 (hex) of their keys. Only hashes are configured, never the keys themselves,
 * so the configuration can be read without giving access away.
 */
@Validated
@ConfigurationProperties(prefix = "security.api-key")
public record ApiKeyProperties(
        @NotBlank String header,
        @NotEmpty Map<String, @Pattern(regexp = "[0-9a-f]{64}", message = "must be a SHA-256 hex hash") String> clients) {
}
