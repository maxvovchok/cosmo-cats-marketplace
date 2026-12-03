package com.cosmocats.marketplace.featuretoggle;

import java.util.Map;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Slf4j
@Configuration
public class FeatureToggleConfig {

    /** Reads every {@code feature.<key>.enabled} from the environment (yaml, env variables, system properties). */
    @Bean
    FeatureFlags featureFlags(Environment environment) {
        Map<String, FeatureSettings> settings = Binder.get(environment)
                .bind("feature", Bindable.mapOf(String.class, FeatureSettings.class))
                .orElse(Map.of());
        FeatureFlags flags = new FeatureFlags(settings.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().enabled())));
        log.info("Feature toggles bound at startup: {}", flags.flags());
        return flags;
    }

    /** {@code feature.<key>.*} settings of one feature. */
    public record FeatureSettings(boolean enabled) {
    }
}
