package com.cosmocats.marketplace.domain.cat;

import java.util.List;
import java.util.Optional;

public interface CosmoCatRepository {

    List<CosmoCat> findAll();

    Optional<CosmoCat> findByEmail(String email);

    CosmoCat save(CosmoCat cat);
}
