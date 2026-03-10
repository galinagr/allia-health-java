package com.allia.care.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import com.allia.care.patients.dto.PaginatedPatientsResponse;
import com.allia.care.patients.dto.PatientResponse;
import com.allia.care.service.PatientsService;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.when;

@WebMvcTest(PatientsController.class)
class PatientsControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PatientsService patientsService;

    @Test
    void testUnauthenticatedShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/patients"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "DOCTOR")
    void testAuthenticatedDoctorCanCreatePatient() throws Exception {
        when(patientsService.createPatient(org.mockito.ArgumentMatchers.any())).thenReturn(
            new PatientResponse(UUID.randomUUID(), "John", "Doe", LocalDate.parse("1990-01-01"), Instant.now())
        );

        mockMvc.perform(post("/patients")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "first_name": "John",
                      "last_name": "Doe",
                      "date_of_birth": "1990-01-01"
                    }
                    """))
            .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "PHARMACIST")
    void testPharmacistCanCallCreateInWebSlice() throws Exception {
        mockMvc.perform(post("/patients")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "first_name": "John",
                      "last_name": "Doe",
                      "date_of_birth": "1990-01-01"
                    }
                    """))
            .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "PHARMACIST")
    void testPharmacistCanReadPatients() throws Exception {
        when(patientsService.findPatients(org.mockito.ArgumentMatchers.any(Pageable.class))).thenReturn(
            new PaginatedPatientsResponse(List.of(), 0, 1, 10, 0)
        );

        mockMvc.perform(get("/patients"))
            .andExpect(status().isOk());
    }
}
