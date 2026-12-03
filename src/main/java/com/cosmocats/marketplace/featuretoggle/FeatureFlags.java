package com.cosmocats.marketplace.featuretoggle;

import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * All {@code feature.<key>.enabled} flags. Keys are normalized (case, '-' and '_' ignored), so
 * {@code cosmoCats}, {@code cosmo-cats} and the environment variable {@code FEATURE_COSMO_CATS_ENABLED} are the same flag.
 * Wrapped in a record because Spring would treat an injected {@code Map<String, X>} as "all beans of type X".
 */
public record FeatureFlags(Map<String, Boolean> flags) {

    public FeatureFlags {
        flags = flags.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(entry -> normalize(entry.getKey()), Map.Entry::getValue, (a, b) -> b));
    }

    /** A feature that is not configured at all is disabled. */
    public boolean isEnabled(String key) {
        return flags.getOrDefault(normalize(key), false);
    }

    static String normalize(String key) {
        return key.replace("-", "").replace("_", "").toLowerCase(Locale.ROOT);
    }
}
