package com.cosmocats.marketplace.featuretoggle;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeatureToggleServiceImpl implements FeatureToggleService {

    private final FeatureFlags featureFlags;

    @Override
    public boolean isEnabled(Feature feature) {
        return featureFlags.isEnabled(feature.key());
    }
}
