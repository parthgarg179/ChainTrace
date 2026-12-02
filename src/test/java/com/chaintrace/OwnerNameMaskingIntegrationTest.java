package com.chaintrace;

import com.chaintrace.company.CompanyRegistry;
import com.chaintrace.company.OwnerNameMasking;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Owner-name masking through the real API, for each mode, in both the JSON response
 * and the CSV certificate. All three companies used here read the BMW India mock
 * database, so the underlying names are always the same: Meera Joshi, then Vikram Rao,
 * then Karan Singh (current owner).
 *
 *   BMW India               -> CURRENT_OWNER_ONLY (its real setting, used in the demo)
 *   unmasked-company (test) -> NONE
 *   masked-full-company (test) -> FULL_MASK
 */
@ChainTraceIntegrationTest
class OwnerNameMaskingIntegrationTest {

    private static final String VIN = "WBA5R1C0XK8B45210";
    private static final String UNMASKED_KEY = "unmasked-test-key";
    private static final String FULL_MASK_KEY = "masked-full-test-key";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private CompanyRegistry companies;

    private String csv(String key, String token) throws Exception {
        byte[] body = mvc.perform(get("/api/v1/products/" + VIN + "/certificate.csv")
                        .header("X-ChainTrace-Key", key)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        return new String(body, StandardCharsets.UTF_8);
    }

    @Test
    void eachCompanyGetsTheModeFromItsYamlAndNoneWhenTheKeyIsMissing() {
        // second-company.yml has no ownerNameMasking line.
        assertEquals(OwnerNameMasking.NONE, companies.getById("second-company").ownerNameMasking());
        assertEquals(OwnerNameMasking.NONE, companies.getById("unmasked-company").ownerNameMasking());
        assertEquals(OwnerNameMasking.CURRENT_OWNER_ONLY, companies.getById("bmw-india").ownerNameMasking());
        assertEquals(OwnerNameMasking.FULL_MASK, companies.getById("masked-full-company").ownerNameMasking());
    }

    @Test
    void noneShowsFullNamesInJsonAndCsv() throws Exception {
        String token = ApiTestSupport.login(mvc, json, UNMASKED_KEY, "karan@bmw.demo");

        mvc.perform(get("/api/v1/products/" + VIN + "/history")
                        .header("X-ChainTrace-Key", UNMASKED_KEY).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owners[0].ownerName").value("Meera Joshi"))
                .andExpect(jsonPath("$.owners[1].ownerName").value("Vikram Rao"))
                .andExpect(jsonPath("$.owners[2].ownerName").value("Karan Singh"))
                .andExpect(jsonPath("$.currentOwner").value("Karan Singh"));

        String certificate = csv(UNMASKED_KEY, token);
        assertTrue(certificate.contains(",Meera Joshi,"));
        assertTrue(certificate.contains(",Karan Singh,"));
    }

    @Test
    void bmwMasksPreviousOwnersInJsonAndCsv() throws Exception {
        String key = ApiTestSupport.BMW_KEY;
        String token = ApiTestSupport.login(mvc, json, key, "karan@bmw.demo");

        mvc.perform(get("/api/v1/products/" + VIN + "/history")
                        .header("X-ChainTrace-Key", key).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owners[0].ownerName").value("M**** J****"))
                .andExpect(jsonPath("$.owners[1].ownerName").value("V***** R**"))
                .andExpect(jsonPath("$.owners[2].ownerName").value("Karan Singh"))
                .andExpect(jsonPath("$.currentOwner").value("Karan Singh"))
                .andExpect(jsonPath("$.previousOwnerCount").value(2));

        String certificate = csv(key, token);
        assertTrue(certificate.contains(",M**** J****,"));
        assertTrue(certificate.contains(",V***** R**,"));
        assertTrue(certificate.contains("Current owner,Karan Singh"));
        assertFalse(certificate.contains("Meera"));
        assertFalse(certificate.contains("Vikram"));
    }

    @Test
    void fullMaskMasksEveryoneInJsonAndCsv() throws Exception {
        String token = ApiTestSupport.login(mvc, json, FULL_MASK_KEY, "karan@bmw.demo");

        mvc.perform(get("/api/v1/products/" + VIN + "/history")
                        .header("X-ChainTrace-Key", FULL_MASK_KEY).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owners[0].ownerName").value("M**** J****"))
                .andExpect(jsonPath("$.owners[2].ownerName").value("K**** S****"))
                .andExpect(jsonPath("$.currentOwner").value("K**** S****"));

        String certificate = csv(FULL_MASK_KEY, token);
        assertTrue(certificate.contains("Current owner,K**** S****"));
        assertFalse(certificate.contains("Meera"));
        assertFalse(certificate.contains("Vikram"));
        assertFalse(certificate.contains("Karan"));
    }

    @Test
    void maskingNeverChangesTheUnderlyingData() throws Exception {
        // Masked lookups ran against the same database; an unmasked company still reads full names.
        String token = ApiTestSupport.login(mvc, json, FULL_MASK_KEY, "meera@bmw.demo");
        mvc.perform(get("/api/v1/products/" + VIN + "/history")
                        .header("X-ChainTrace-Key", FULL_MASK_KEY).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        String unmaskedToken = ApiTestSupport.login(mvc, json, UNMASKED_KEY, "meera@bmw.demo");
        mvc.perform(get("/api/v1/products/" + VIN + "/history")
                        .header("X-ChainTrace-Key", UNMASKED_KEY).header("Authorization", "Bearer " + unmaskedToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owners[0].ownerName").value("Meera Joshi"));
    }
}
