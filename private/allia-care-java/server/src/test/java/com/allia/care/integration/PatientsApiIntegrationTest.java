package com.allia.care.integration;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
class PatientsApiIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Value("${RBAC_DOCTOR_PASSWORD}")
    private String doctorPassword;

    @Value("${RBAC_PHARMACIST_PASSWORD}")
    private String pharmacistPassword;

    @Test
    void shouldCreateAndReadPatientsWithRbac() throws Exception {
        mockMvc.perform(post("/patients")
                .with(httpBasic("doctor", doctorPassword))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "first_name": "John",
                      "last_name": "Doe",
                      "date_of_birth": "1990-01-01"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andExpect(jsonPath("$.first_name").value("John"));

        mockMvc.perform(get("/patients")
                .with(httpBasic("pharmacist", pharmacistPassword)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
            .andExpect(jsonPath("$.data[*].first_name", org.hamcrest.Matchers.hasItem("John")));
    }

    @Test
    void pharmacistCannotCreatePatient() throws Exception {
        mockMvc.perform(post("/patients")
                .with(httpBasic("pharmacist", pharmacistPassword))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "first_name": "John",
                      "last_name": "Doe",
                      "date_of_birth": "1990-01-01"
                    }
                    """))
            .andExpect(status().isForbidden());
    }
}
