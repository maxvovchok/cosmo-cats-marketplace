package com.cosmocats.marketplace.web.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.List;
import java.util.Locale;

public class CosmicWordValidator implements ConstraintValidator<CosmicWordCheck, String> {

    /** Stems, so plural forms ("stars", "galaxies") match too. */
    private static final List<String> COSMIC_STEMS = List.of(
            "star", "galax", "comet", "cosmo", "cosmic", "space", "nebula", "planet", "moon",
            "orbit", "meteor", "asteroid", "rocket", "astro", "milky way", "universe", "lunar", "solar");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }
        String lower = value.toLowerCase(Locale.ROOT);
        return COSMIC_STEMS.stream().anyMatch(lower::contains);
    }
}
