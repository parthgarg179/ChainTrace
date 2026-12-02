package com.chaintrace;

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Shared setup for every end-to-end test. Besides BMW India (src/main/resources),
 * it also loads the test-only companies in src/test/resources/companies, by scanning
 * every "companies" folder on the classpath. All test classes use the same settings,
 * so Spring starts the application once and reuses it.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = "chaintrace.companies-location=classpath*:companies/*.yml")
@AutoConfigureMockMvc
public @interface ChainTraceIntegrationTest {
}
