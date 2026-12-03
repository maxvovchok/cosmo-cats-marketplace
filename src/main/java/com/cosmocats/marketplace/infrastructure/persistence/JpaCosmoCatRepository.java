package com.cosmocats.marketplace.infrastructure.persistence;

import com.cosmocats.marketplace.domain.cat.CosmoCat;
import com.cosmocats.marketplace.domain.cat.CosmoCatRepository;
import com.cosmocats.marketplace.infrastructure.persistence.entity.CosmoCatEntity;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaCosmoCatRepository implements CosmoCatRepository {

    private final CosmoCatJpaRepository cosmoCatJpaRepository;
    private final EntityMapper entityMapper;

    @Override
    public List<CosmoCat> findAll() {
        return cosmoCatJpaRepository.findAll(Sort.by("name")).stream().map(entityMapper::toCosmoCat).toList();
    }

    @Override
    public Optional<CosmoCat> findByEmail(String email) {
        return cosmoCatJpaRepository.findByEmailIgnoreCase(email).map(entityMapper::toCosmoCat);
    }

    @Override
    public CosmoCat save(CosmoCat cat) {
        CosmoCatEntity entity = cosmoCatJpaRepository.findByEmailIgnoreCase(cat.getEmail()).orElseGet(CosmoCatEntity::new);
        entity.setName(cat.getName());
        entity.setHomePlanet(cat.getHomePlanet());
        entity.setEmail(cat.getEmail());
        return entityMapper.toCosmoCat(cosmoCatJpaRepository.saveAndFlush(entity));
    }
}
