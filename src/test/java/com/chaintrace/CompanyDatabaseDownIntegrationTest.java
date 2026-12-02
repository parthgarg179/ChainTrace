package com.chaintrace;

import com.chaintrace.auth.CustomerSession;
import com.chaintrace.auth.SessionStore;
import com.chaintrace.company.CompanyRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SPEC N5: a company whose database is down must not stop ChainTrace from starting,
 * and its lookups must fail cleanly with 503 COMPANY_DATA_UNAVAILABLE.
 * Uses the test-only src/test/resources/companies/broken-company.yml.
 *
 * Note: the 503 arrives only after the connection pool gives up waiting (Hikari's
 * default timeout is 30 seconds), so this test is slow on purpose.
 */
@ChainTraceIntegrationTest
class CompanyDatabaseDownIntegrationTest {

    private static final String BROKEN_KEY = "broken-company-test-key";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CompanyRegistry companies;

    @Autowired
    private SessionStore sessions;

    @Test
    void appStartsAndBrokenCompanyIsStillLicensed() throws Exception {
        // The application context loaded, so startup did not fail on the bad database.
        assertEquals("Broken Company (test)", companies.getById("broken-company").displayName());

        // Company info comes from YAML, not the database, so it still answers.
        mvc.perform(get("/api/v1/company").header("X-ChainTrace-Key", BROKEN_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("broken-company"));
    }

    @Test
    void lookupReturns503WhenCompanyDatabaseIsUnreachable() throws Exception {
        // Login would also need the (down) database, so the session is created directly.
        CustomerSession session = sessions.create("broken-company", "C-1", "Test Customer");

        mvc.perform(get("/api/v1/products/WBA5R1C0XK8B45210/history")
                        .header("X-ChainTrace-Key", BROKEN_KEY)
                        .header("Authorization", "Bearer " + session.token()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("COMPANY_DATA_UNAVAILABLE"));
    }
}
