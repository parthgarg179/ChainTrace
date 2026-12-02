package com.chaintrace;

import com.chaintrace.company.CompanyConfig;
import com.chaintrace.company.CompanyRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SPEC N6, "adding a company needs no Java": two companies with completely different
 * database designs (BMW India: cars, split names, transfer codes, SHA-256 passwords;
 * the test-only second company: phones, IMEI with Luhn check, BCrypt passwords) go
 * through exactly the same flow and the same Java classes, and give the same response
 * shape. The only difference between them is their YAML file.
 */
@ChainTraceIntegrationTest
class TwoCompaniesSameCodeIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private CompanyRegistry companies;

    /** key, customer email, product id, expected model, id label, owner count, current owner. */
    static Stream<Arguments> bothCompanies() {
        return Stream.of(
                Arguments.of(ApiTestSupport.BMW_KEY, "karan@bmw.demo", "WBA5R1C0XK8B45210",
                        "BMW 3 Series Gran Limousine", "VIN", 3, "Karan Singh"),
                Arguments.of(ApiTestSupport.SECOND_COMPANY_KEY, "asha@second.test", "356098123456786",
                        "Test Phone X", "IMEI", 2, "Dev Kapoor"));
    }

    @ParameterizedTest(name = "{1} looks up {2}")
    @MethodSource("bothCompanies")
    void sameFlowWorksForBothCompanies(String key, String email, String productId, String model,
                                       String idLabel, int ownerCount, String currentOwner) throws Exception {
        String token = ApiTestSupport.login(mvc, json, key, email);

        mvc.perform(get("/api/v1/company").header("X-ChainTrace-Key", key))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idLabel").value(idLabel));

        mvc.perform(get("/api/v1/products/" + productId + "/history")
                        .header("X-ChainTrace-Key", key)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VERIFIED"))
                .andExpect(jsonPath("$.idLabel").value(idLabel))
                .andExpect(jsonPath("$.productId").value(productId))
                .andExpect(jsonPath("$.product.model").value(model))
                .andExpect(jsonPath("$.product.warrantyStatus").value("EXPIRED"))
                .andExpect(jsonPath("$.owners", hasSize(ownerCount)))
                .andExpect(jsonPath("$.owners[0].sequence").value(1))
                .andExpect(jsonPath("$.owners[0].purchaseDate", notNullValue()))
                .andExpect(jsonPath("$.owners[0].ownedUntil", notNullValue()))
                .andExpect(jsonPath("$.currentOwner").value(currentOwner))
                .andExpect(jsonPath("$.previousOwnerCount").value(ownerCount - 1));

        byte[] csv = mvc.perform(get("/api/v1/products/" + productId + "/certificate.csv")
                        .header("X-ChainTrace-Key", key)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        String text = new String(csv, StandardCharsets.UTF_8);
        assertTrue(text.contains("Model," + model));
        assertTrue(text.contains("Current owner," + currentOwner));
    }

    @Test
    void theCompaniesReallyHaveDifferentSchemasAndRules() {
        CompanyConfig bmw = companies.getById("bmw-india");
        CompanyConfig second = companies.getById("second-company");

        assertNotEquals(bmw.productType(), second.productType());
        assertNotEquals(bmw.passwordEncoding(), second.passwordEncoding());
        assertNotEquals(bmw.luhnCheck(), second.luhnCheck());
        assertNotEquals(bmw.datasource().url(), second.datasource().url());
        assertTrue(bmw.queries().product().contains("FROM vehicles"));
        assertTrue(second.queries().product().contains("FROM handsets"));
    }

    @Test
    void secondCompanyAppliesItsOwnIdRules() throws Exception {
        String token = ApiTestSupport.login(mvc, json, ApiTestSupport.SECOND_COMPANY_KEY, "dev@second.test");

        // Same 15 digits, wrong Luhn check digit: rejected before any database query.
        mvc.perform(get("/api/v1/products/356098123456789/history")
                        .header("X-ChainTrace-Key", ApiTestSupport.SECOND_COMPANY_KEY)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PRODUCT_ID"));
    }
}
