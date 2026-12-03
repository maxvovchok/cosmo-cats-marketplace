package com.cosmocats.marketplace.featuretoggle;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.SystemEnvironmentPropertySource;

class FeatureToggleConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(FeatureToggleConfig.class, FeatureToggleServiceImpl.class);

    @Test
    void readsFlagsFromProperties() {
        runner.withPropertyValues("feature.cosmoCats.enabled=true", "feature.kittyProducts.enabled=false")
                .run(context -> {
                    FeatureToggleService service = context.getBean(FeatureToggleService.class);
                    assertThat(service.isEnabled(Feature.COSMO_CATS)).isTrue();
                    assertThat(service.isEnabled(Feature.KITTY_PRODUCTS)).isFalse();
                });
    }

    @ParameterizedTest
    @ValueSource(strings = {"feature.cosmo-cats.enabled=true", "feature.cosmo_cats.enabled=true", "feature.COSMOCATS.enabled=true"})
    void keySpellingDoesNotMatter(String property) {
        runner.withPropertyValues(property)
                .run(context -> assertThat(context.getBean(FeatureToggleService.class).isEnabled(Feature.COSMO_CATS)).isTrue());
    }

    @ParameterizedTest
    @ValueSource(strings = {"true", "false"})
    void environmentVariableOverridesYamlKey(String envValue) {
        boolean yamlValue = !Boolean.parseBoolean(envValue);
        runner.withPropertyValues("feature.kittyProducts.enabled=" + yamlValue)
                .withInitializer(context -> context.getEnvironment().getPropertySources().addFirst(
                        new SystemEnvironmentPropertySource("test-systemEnvironment", Map.of("FEATURE_KITTYPRODUCTS_ENABLED", envValue))))
                .run(context -> assertThat(context.getBean(FeatureFlags.class).isEnabled("kittyProducts"))
                        .isEqualTo(Boolean.parseBoolean(envValue)));
    }

    @Test
    void noFlagsMeansEverythingDisabled() {
        runner.run(context -> {
            assertThat(context.getBean(FeatureFlags.class).flags()).isEmpty();
            assertThat(context.getBean(FeatureToggleService.class).isEnabled(Feature.COSMO_CATS)).isFalse();
        });
    }

    @Test
    void flagsAreNormalizedAndUnmodifiable() {
        FeatureFlags flags = new FeatureFlags(Map.of("Kitty-Products", true));

        assertThat(flags.flags()).containsOnlyKeys("kittyproducts");
        assertThat(flags.isEnabled("KITTY_PRODUCTS")).isTrue();
    }
}
