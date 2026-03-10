package com.allia.care.integration;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testng.annotations.Test;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TreatmentPlansApiIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${RBAC_DOCTOR_PASSWORD}")
    private String doctorPassword;

    @Value("${RBAC_NURSE_PASSWORD}")
    private String nursePassword;

    @Value("${RBAC_PHARMACIST_PASSWORD}")
    private String pharmacistPassword;

    @Test
    void testShouldCreateAndUpdateTreatmentPlanWithRbac() throws Exception {
        UUID patientId = createPatient("John", "PlanOwner");
        UUID treatmentPlanId = createTreatmentPlan(patientId);

        mockMvc.perform(patch("/treatment-plans/{id}/status", treatmentPlanId)
                .with(httpBasic("nurse", nursePassword))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "status": "COMPLETED"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(treatmentPlanId.toString()))
            .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void testPharmacistCannotUpdateTreatmentPlanStatus() throws Exception {
        UUID patientId = createPatient("Alice", "Forbidden");
        UUID treatmentPlanId = createTreatmentPlan(patientId);

        mockMvc.perform(patch("/treatment-plans/{id}/status", treatmentPlanId)
                .with(httpBasic("pharmacist", pharmacistPassword))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "status": "COMPLETED"
                    }
                    """))
            .andExpect(status().isForbidden());
    }

    private UUID createPatient(String firstName, String lastName) throws Exception {
        MvcResult result = mockMvc.perform(post("/patients")
                .with(httpBasic("doctor", doctorPassword))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "first_name": "%s",
                      "last_name": "%s",
                      "date_of_birth": "1991-01-01"
                    }
                    """.formatted(firstName, lastName)))
            .andExpect(status().isCreated())
            .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(body.get("id").asText());
    }

    private UUID createTreatmentPlan(UUID patientId) throws Exception {
        MvcResult result = mockMvc.perform(post("/treatment-plans")
                .with(httpBasic("doctor", doctorPassword))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "patient_id": "%s",
                      "name": "Recovery Plan",
                      "start_date": "2026-01-01"
                    }
                    """.formatted(patientId)))
            .andExpect(status().isCreated())
            .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(body.get("id").asText());
    }
}
