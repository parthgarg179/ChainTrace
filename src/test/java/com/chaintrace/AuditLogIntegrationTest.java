package com.chaintrace;

import com.chaintrace.audit.AuditEvent;
import com.chaintrace.audit.AuditLog;
import com.chaintrace.audit.AuditLogRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Rule 1 / SPEC F12: the audit_log is the only thing ChainTrace stores, and it holds
 * the customer's id and the product id, never a name, email or other ownership data.
 */
@ChainTraceIntegrationTest
class AuditLogIntegrationTest {

    private static final String KEY = ApiTestSupport.BMW_KEY;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private AuditLogRepository auditLog;

    /** ChainTrace's own database (not a company database). */
    @Autowired
    private JdbcTemplate chainTraceDb;

    @Test
    void loginsAndLookupsAreAuditedWithIdsOnly() throws Exception {
        long lastIdBefore = auditLog.findAll().stream().mapToLong(AuditLog::getId).max().orElse(0);

        mvc.perform(post("/api/v1/auth/login").header("X-ChainTrace-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ApiTestSupport.loginBody("karan@bmw.demo", "wrong")))
                .andExpect(status().isUnauthorized());
        String token = ApiTestSupport.login(mvc, json, KEY, "karan@bmw.demo");
        mvc.perform(get("/api/v1/products/WBA5R1C0XK8B45210/history")
                        .header("X-ChainTrace-Key", KEY).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/products/WBA99ZZ99S9999999/history")
                        .header("X-ChainTrace-Key", KEY).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        List<AuditLog> entries = auditLog.findAll().stream()
                .filter(entry -> entry.getId() > lastIdBefore)
                .sorted(Comparator.comparing(AuditLog::getId))
                .toList();

        assertEquals(List.of(AuditEvent.LOGIN_FAILED, AuditEvent.LOGIN_SUCCESS,
                        AuditEvent.LOOKUP_VERIFIED, AuditEvent.LOOKUP_NOT_FOUND),
                entries.stream().map(AuditLog::getEvent).toList());

        AuditLog failed = entries.get(0);
        assertNull(failed.getCustomerId(), "a failed login has no customer yet");
        assertNull(failed.getProductId());

        AuditLog success = entries.get(1);
        assertEquals("BI1001", success.getCustomerId());
        assertNull(success.getProductId());

        AuditLog verified = entries.get(2);
        assertEquals("bmw-india", verified.getCompanyId());
        assertEquals("BI1001", verified.getCustomerId());
        assertEquals("WBA5R1C0XK8B45210", verified.getProductId());

        assertEquals("WBA99ZZ99S9999999", entries.get(3).getProductId());

        // Nothing personal anywhere: not the customer's name, not their email, not other owners.
        for (AuditLog entry : entries) {
            String everyValue = String.join("|", Stream.of(entry.getCompanyId(), entry.getCustomerId(),
                    entry.getEvent(), entry.getProductId()).map(String::valueOf).toList());
            for (String personal : List.of("Karan", "Singh", "karan@bmw.demo", "Meera", "Vikram")) {
                assertFalse(everyValue.contains(personal), "audit entry contains '" + personal + "'");
            }
        }
    }

    @Test
    void auditTableHasNoColumnForNamesOrOwnershipData() {
        List<String> columns = chainTraceDb.queryForList(
                "SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_NAME = 'AUDIT_LOG'", String.class);

        assertEquals(Set.of("ID", "COMPANY_ID", "CUSTOMER_ID", "EVENT", "PRODUCT_ID", "OCCURRED_AT"),
                Set.copyOf(columns));
    }
}
