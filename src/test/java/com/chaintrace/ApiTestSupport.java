package com.chaintrace;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Small helper shared by the end-to-end tests, so each test reads as the flow it checks. */
final class ApiTestSupport {

    static final String BMW_KEY = "bmw-demo-key-2b81e4";
    static final String SECOND_COMPANY_KEY = "second-company-test-key";
    static final String PASSWORD = "demo123";

    private ApiTestSupport() {
    }

    /** Signs in through the real API and returns the bearer token. */
    static String login(MockMvc mvc, ObjectMapper json, String apiKey, String email) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login")
                        .header("X-ChainTrace-Key", apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(email, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("token").asText();
    }

    static String loginBody(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }
}
