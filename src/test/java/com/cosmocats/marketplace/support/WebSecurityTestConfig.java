package com.cosmocats.marketplace.support;

import com.cosmocats.marketplace.security.SecurityConfig;
import com.cosmocats.marketplace.security.SecurityProblemHandler;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;

/**
 * The real filter chains for {@code @WebMvcTest} slices; users come from {@code @WithMockUser} or {@code jwt()}.
 * The real JWT decoder fetches keys lazily, so it is never called in these tests.
 */
@TestConfiguration(proxyBeanMethods = false)
@Import({SecurityConfig.class, SecurityProblemHandler.class})
public class WebSecurityTestConfig {
}
