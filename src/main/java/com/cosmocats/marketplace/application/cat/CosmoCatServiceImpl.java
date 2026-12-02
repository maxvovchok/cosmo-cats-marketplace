package com.cosmocats.marketplace.application.cat;

import com.cosmocats.marketplace.domain.cat.CosmoCat;
import com.cosmocats.marketplace.domain.cat.CosmoCatRepository;
import com.cosmocats.marketplace.featuretoggle.Feature;
import com.cosmocats.marketplace.featuretoggle.FeatureToggle;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CosmoCatServiceImpl implements CosmoCatService {

    private final CosmoCatRepository cosmoCatRepository;

    @Override
    @Transactional(readOnly = true)
    @FeatureToggle(Feature.COSMO_CATS)
    public List<CosmoCat> getCosmoCats() {
        return cosmoCatRepository.findAll();
    }
}
