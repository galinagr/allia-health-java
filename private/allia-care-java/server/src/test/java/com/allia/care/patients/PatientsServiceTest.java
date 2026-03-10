package com.allia.care.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.allia.care.common.NotFoundException;
import com.allia.care.dao.PatientDao;
import com.allia.care.dao.entity.Patient;
import com.allia.care.events.DomainEventPublisher;
import com.allia.care.patients.dto.CreatePatientRequest;
import com.allia.care.patients.dto.PaginatedPatientsResponse;
import com.allia.care.patients.dto.PatientResponse;
import com.allia.care.service.impl.PatientsServiceImpl;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class PatientsServiceTest {

    @Mock
    private PatientDao patientDao;

    @Mock
    private DomainEventPublisher domainEventPublisher;

    @InjectMocks
    private PatientsServiceImpl patientsService;

    @Test
    void testCreateShouldPersistAndReturnPatient() {
        CreatePatientRequest request = new CreatePatientRequest();
        request.setFirstName("John");
        request.setLastName("Doe");
        request.setDateOfBirth(LocalDate.of(1990, 1, 1));

        Patient saved = new Patient();
        saved.setId(UUID.randomUUID());
        saved.setFirstName("John");
        saved.setLastName("Doe");
        saved.setDateOfBirth(LocalDate.of(1990, 1, 1));
        saved.setCreatedAt(Instant.now());

        when(patientDao.save(any(Patient.class))).thenReturn(saved);

        PatientResponse result = patientsService.createPatient(request);

        assertThat(result.firstName()).isEqualTo("John");
        assertThat(result.lastName()).isEqualTo("Doe");
        assertThat(result.id()).isNotNull();
    }

    @Test
    void testFindOneShouldThrowWhenPatientIsMissing() {
        UUID id = UUID.randomUUID();
        when(patientDao.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> patientsService.findPatientById(id))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("not found");
    }

    @Test
    void testFindAllShouldClampPaginationValues() {
        Patient patient = new Patient();
        patient.setId(UUID.randomUUID());
        patient.setFirstName("Jane");
        patient.setLastName("Doe");
        patient.setDateOfBirth(LocalDate.of(1985, 5, 5));
        patient.setCreatedAt(Instant.now());

        when(patientDao.findAll(PageRequest.of(0, 100, org.springframework.data.domain.Sort.by(
            org.springframework.data.domain.Sort.Direction.DESC,
            "createdAt"
        )))).thenReturn(new PageImpl<>(List.of(patient), PageRequest.of(0, 100), 1));

        PaginatedPatientsResponse response = patientsService.findPatients(Pageable.ofSize(500).withPage(0));

        assertThat(response.page()).isEqualTo(1);
        assertThat(response.limit()).isEqualTo(100);
        assertThat(response.total()).isEqualTo(1);
        assertThat(response.data()).hasSize(1);
    }
}
