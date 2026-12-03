package com.cosmocats.marketplace.featuretoggle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

class FeatureToggleAspectTest {

    @FeatureToggle(Feature.KITTY_PRODUCTS)
    static class ClassLevelToggled {
        public String plain() {
            return "plain";
        }

        @FeatureToggle(Feature.COSMO_CATS)
        public String overridden() {
            return "overridden";
        }
    }

    static class NotToggled {
        public String run() {
            return "run";
        }
    }

    private static <T> T proxy(T target, Map<String, Boolean> flags) {
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.setProxyTargetClass(true);
        factory.addAspect(new FeatureToggleAspect(new FeatureToggleServiceImpl(new FeatureFlags(flags))));
        return factory.getProxy();
    }

    @Test
    void classAnnotationGuardsEveryMethod() {
        ClassLevelToggled service = proxy(new ClassLevelToggled(), Map.of("kittyProducts", false, "cosmoCats", true));

        assertThatThrownBy(service::plain).isInstanceOf(FeatureNotAvailableException.class);
    }

    @Test
    void methodAnnotationWinsOverClassAnnotation() {
        ClassLevelToggled service = proxy(new ClassLevelToggled(), Map.of("kittyProducts", false, "cosmoCats", true));

        assertThat(service.overridden()).isEqualTo("overridden");
    }

    @Test
    void enabledClassLevelFeatureRuns() {
        ClassLevelToggled service = proxy(new ClassLevelToggled(), Map.of("kittyProducts", true));

        assertThat(service.plain()).isEqualTo("plain");
    }

    @Test
    void classesWithoutAnnotationAreNotTouched() {
        NotToggled service = proxy(new NotToggled(), Map.of());

        assertThat(service.run()).isEqualTo("run");
    }

    @Test
    void matchedMethodWithoutAnnotationFailsLoudly() throws Exception {
        FeatureToggleAspect aspect = new FeatureToggleAspect(feature -> true);
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(NotToggled.class.getMethod("run"));
        when(joinPoint.getTarget()).thenReturn(new NotToggled());

        assertThatThrownBy(() -> aspect.checkFeature(joinPoint))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("run");
    }
}
