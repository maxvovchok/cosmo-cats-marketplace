package com.cosmocats.marketplace.domain.cat;

import lombok.Builder;
import lombok.Value;

/** A cosmo cat: customer and seller of the marketplace. */
@Value
@Builder
public class CosmoCat {
    String name;
    String homePlanet;
    String email;
}
