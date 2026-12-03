package com.cosmocats.marketplace.web.cat;

import com.cosmocats.marketplace.domain.cat.CosmoCat;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CosmoCatMapper {

    CosmoCatResponseDto toDto(CosmoCat cat);
}
