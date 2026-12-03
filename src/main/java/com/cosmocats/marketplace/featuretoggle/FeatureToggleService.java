package com.cosmocats.marketplace.featuretoggle;

public interface FeatureToggleService {

    boolean isEnabled(Feature feature);
}
