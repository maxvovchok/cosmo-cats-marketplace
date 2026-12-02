package com.cosmocats.marketplace.application.cat;

import com.cosmocats.marketplace.domain.cat.CosmoCat;
import com.cosmocats.marketplace.featuretoggle.Feature;
import com.cosmocats.marketplace.featuretoggle.FeatureToggle;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CosmoCatServiceImpl implements CosmoCatService {

    private static final List<CosmoCat> COSMO_CATS = List.of(
            CosmoCat.builder().name("Captain Whiskers").homePlanet("Mars").email("whiskers@cosmo-cats.space").build(),
            CosmoCat.builder().name("Luna").homePlanet("Moon").email("luna@cosmo-cats.space").build(),
            CosmoCat.builder().name("Nebula").homePlanet("Orion").email("nebula@cosmo-cats.space").build());

    @Override
    @FeatureToggle(Feature.COSMO_CATS)
    public List<CosmoCat> getCosmoCats() {
        return COSMO_CATS;
    }
}
