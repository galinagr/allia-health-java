package com.allia.care.treatmentplans;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.allia.care.controller.TreatmentPlansController;
import com.allia.care.service.TreatmentPlansService;
import com.allia.care.treatmentplans.dto.TreatmentPlanResponse;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TreatmentPlansController.class)
class TreatmentPlansControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TreatmentPlansService treatmentPlansService;

    @Test
    @WithMockUser(roles = "DOCTOR")
    void testDoctorCanCreateTreatmentPlan() throws Exception {
        UUID patientId = UUID.randomUUID();
        when(treatmentPlansService.createTreatmentPlan(any())).thenReturn(
            new TreatmentPlanResponse(
                UUID.randomUUID(),
                patientId,
                "Plan A",
                TreatmentPlanStatus.ACTIVE,
                LocalDate.of(2026, 1, 1),
                null,
                Instant.now()
            )
        );

        mockMvc.perform(post("/treatment-plans")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "patient_id": "%s",
                      "name": "Plan A",
                      "start_date": "2026-01-01"
                    }
                    """.formatted(patientId)))
            .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "PHARMACIST")
    void testPharmacistCanCallCreateTreatmentPlanInWebSlice() throws Exception {
        UUID patientId = UUID.randomUUID();
        when(treatmentPlansService.createTreatmentPlan(any())).thenReturn(
            new TreatmentPlanResponse(
                UUID.randomUUID(),
                patientId,
                "Plan A",
                TreatmentPlanStatus.ACTIVE,
                LocalDate.of(2026, 1, 1),
                null,
                Instant.now()
            )
        );

        mockMvc.perform(post("/treatment-plans")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "patient_id": "%s",
                      "name": "Plan A",
                      "start_date": "2026-01-01"
                    }
                    """.formatted(patientId)))
            .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "NURSE")
    void testNurseCanUpdateStatus() throws Exception {
        UUID treatmentPlanId = UUID.randomUUID();
        UUID patientId = UUID.randomUUID();
        when(treatmentPlansService.updateTreatmentPlanStatus(eq(treatmentPlanId), any())).thenReturn(
            new TreatmentPlanResponse(
                treatmentPlanId,
                patientId,
                "Plan A",
                TreatmentPlanStatus.COMPLETED,
                LocalDate.of(2026, 1, 1),
                null,
                Instant.now()
            )
        );

        mockMvc.perform(patch("/treatment-plans/{id}/status", treatmentPlanId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "status": "COMPLETED"
                    }
                    """))
            .andExpect(status().isOk());
    }
}
