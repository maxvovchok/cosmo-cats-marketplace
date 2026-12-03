package com.cosmocats.marketplace.web.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CosmicWordValidatorTest {

    private final CosmicWordValidator validator = new CosmicWordValidator();

    @ParameterizedTest
    @ValueSource(strings = {"Star Yarn", "GALAXY milk", "Comet toy", "Two stars", "Galaxies of catnip", "Milky Way cream", "Asteroid ball"})
    void acceptsNamesWithCosmicWords(String name) {
        assertThat(validator.isValid(name, null)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Ordinary Fish", "Yarn ball", "Milk"})
    void rejectsNamesWithoutCosmicWords(String name) {
        assertThat(validator.isValid(name, null)).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void leavesBlankValuesToNotBlank(String name) {
        assertThat(validator.isValid(name, null)).isTrue();
    }
}
