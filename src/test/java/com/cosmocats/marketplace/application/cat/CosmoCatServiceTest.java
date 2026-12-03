package com.cosmocats.marketplace.application.cat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cosmocats.marketplace.domain.cat.CosmoCat;
import com.cosmocats.marketplace.domain.cat.CosmoCatRepository;
import java.util.List;
import java.util.Optional;
import com.cosmocats.marketplace.featuretoggle.FeatureFlags;
import com.cosmocats.marketplace.featuretoggle.FeatureNotAvailableException;
import com.cosmocats.marketplace.featuretoggle.FeatureToggleAspect;
import com.cosmocats.marketplace.featuretoggle.FeatureToggleServiceImpl;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

/** Goes through a real proxy with the real aspect: a mocked toggle service would pass even if the pointcut matched nothing. */
class CosmoCatServiceTest {

    private static final class FixedCats implements CosmoCatRepository {
        @Override
        public List<CosmoCat> findAll() {
            return List.of(CosmoCat.builder().name("Luna").homePlanet("Moon").email("luna@cosmo-cats.space").build());
        }

        @Override
        public Optional<CosmoCat> findByEmail(String email) {
            return Optional.empty();
        }

        @Override
        public CosmoCat save(CosmoCat cat) {
            return cat;
        }
    }

    private static CosmoCatService serviceWithFlags(Map<String, Boolean> flags) {
        AspectJProxyFactory factory = new AspectJProxyFactory(new CosmoCatServiceImpl(new FixedCats()));
        factory.addAspect(new FeatureToggleAspect(new FeatureToggleServiceImpl(new FeatureFlags(flags))));
        return factory.getProxy();
    }

    @Test
    void getCosmoCatsWorksWhenFeatureIsEnabled() {
        CosmoCatService service = serviceWithFlags(Map.of("cosmoCats", true));

        assertThat(service.getCosmoCats()).extracting(CosmoCat::getName).contains("Luna");
    }

    @Test
    void getCosmoCatsThrowsWhenFeatureIsDisabled() {
        CosmoCatService service = serviceWithFlags(Map.of("cosmoCats", false));

        assertThatThrownBy(service::getCosmoCats)
                .isInstanceOf(FeatureNotAvailableException.class)
                .hasMessageContaining("cosmoCats");
    }

    @Test
    void getCosmoCatsThrowsWhenFlagIsMissing() {
        CosmoCatService service = serviceWithFlags(Map.of());

        assertThatThrownBy(service::getCosmoCats).isInstanceOf(FeatureNotAvailableException.class);
    }

    @Test
    void otherFlagsDoNotAffectThisFeature() {
        CosmoCatService service = serviceWithFlags(Map.of("cosmoCats", true, "kittyProducts", false));

        assertThat(service.getCosmoCats()).isNotEmpty();
    }
}
