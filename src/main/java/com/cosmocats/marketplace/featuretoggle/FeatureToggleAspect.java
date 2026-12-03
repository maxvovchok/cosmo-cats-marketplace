package com.cosmocats.marketplace.featuretoggle;

import java.lang.reflect.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;

/** Lets a {@link FeatureToggle} method run only when its feature is enabled. */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class FeatureToggleAspect {

    private final FeatureToggleService featureToggleService;

    @Around("@annotation(com.cosmocats.marketplace.featuretoggle.FeatureToggle)"
            + " || @within(com.cosmocats.marketplace.featuretoggle.FeatureToggle)")
    public Object checkFeature(ProceedingJoinPoint joinPoint) throws Throwable {
        Feature feature = resolveFeature(joinPoint);
        if (!featureToggleService.isEnabled(feature)) {
            log.info("Call to {} rejected: feature '{}' is disabled", joinPoint.getSignature().toShortString(), feature.key());
            throw new FeatureNotAvailableException(feature);
        }
        return joinPoint.proceed();
    }

    private Feature resolveFeature(ProceedingJoinPoint joinPoint) {
        Method signatureMethod = ((MethodSignature) joinPoint.getSignature()).getMethod();
        Class<?> targetClass = joinPoint.getTarget() != null
                ? AopUtils.getTargetClass(joinPoint.getTarget()) : signatureMethod.getDeclaringClass();
        // behind a JDK proxy the signature holds the interface method, the annotation is on the implementation
        Method method = AopUtils.getMostSpecificMethod(signatureMethod, targetClass);
        FeatureToggle toggle = AnnotatedElementUtils.findMergedAnnotation(method, FeatureToggle.class);
        if (toggle == null) {
            toggle = AnnotatedElementUtils.findMergedAnnotation(targetClass, FeatureToggle.class);
        }
        if (toggle == null) {
            throw new IllegalStateException("@FeatureToggle matched " + method + " but no annotation was found on it or its class");
        }
        return toggle.value();
    }
}
