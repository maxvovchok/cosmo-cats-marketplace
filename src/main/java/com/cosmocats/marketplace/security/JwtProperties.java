package com.cosmocats.marketplace.security;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Where the public keys of the identity provider are and what a token must claim. */
@Validated
@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(@NotBlank String jwkSetUri, @NotBlank String issuer, @NotBlank String audience) {
}
