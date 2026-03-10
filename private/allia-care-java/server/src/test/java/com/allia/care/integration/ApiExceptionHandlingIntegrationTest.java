package com.allia.care.integration;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testng.annotations.Test;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiExceptionHandlingIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Value("${RBAC_DOCTOR_PASSWORD}")
    private String doctorPassword;

    @Test
    void shouldReturnNotFoundForMissingPatient() throws Exception {
        mockMvc.perform(get("/patients/{id}", UUID.randomUUID())
                .with(httpBasic("doctor", doctorPassword)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.message[0]").value(org.hamcrest.Matchers.containsString("not found")));
    }

    @Test
    void shouldReturnBadRequestForInvalidUuidPathVariable() throws Exception {
        mockMvc.perform(get("/patients/{id}", "not-a-uuid")
                .with(httpBasic("doctor", doctorPassword)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.message[0]").value(org.hamcrest.Matchers.containsString("parameter 'id'")));
    }

    @Test
    void shouldReturnBadRequestForMalformedPayload() throws Exception {
        mockMvc.perform(post("/patients")
                .with(httpBasic("doctor", doctorPassword))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "first_name": "John",
                      "last_name": "Doe",
                      "date_of_birth": "1990-99-99"
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.message[0]").value(org.hamcrest.Matchers.anyOf(
                org.hamcrest.Matchers.containsString("date"),
                org.hamcrest.Matchers.containsString("Malformed request body")
            )));
    }
}
