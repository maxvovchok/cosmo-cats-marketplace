package com.cosmocats.marketplace.application.cat;

import com.cosmocats.marketplace.domain.cat.CosmoCat;
import java.util.List;

public interface CosmoCatService {

    List<CosmoCat> getCosmoCats();
}
