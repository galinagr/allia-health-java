package com.allia.care.treatmentplans;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.allia.care.common.BadRequestException;
import com.allia.care.common.NotFoundException;
import com.allia.care.dao.PatientDao;
import com.allia.care.dao.TreatmentPlanDao;
import com.allia.care.dao.entity.Patient;
import com.allia.care.dao.entity.TreatmentPlan;
import com.allia.care.dao.entity.TreatmentPlanStatus;
import com.allia.care.events.DomainEventPublisher;
import com.allia.care.service.impl.TreatmentPlansServiceImpl;
import com.allia.care.treatmentplans.dto.CreateTreatmentPlanRequest;
import com.allia.care.treatmentplans.dto.UpdateTreatmentPlanStatusRequest;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TreatmentPlansServiceTest {

    @Mock
    private TreatmentPlanDao treatmentPlanDao;

    @Mock
    private PatientDao patientDao;

    @Mock
    private DomainEventPublisher domainEventPublisher;

    @InjectMocks
    private TreatmentPlansServiceImpl treatmentPlansService;

    @Test
    void createShouldRejectWhenEndDateBeforeStartDate() {
        UUID patientId = UUID.randomUUID();
        Patient patient = new Patient();
        patient.setId(patientId);
        when(patientDao.findById(patientId)).thenReturn(Optional.of(patient));

        CreateTreatmentPlanRequest request = new CreateTreatmentPlanRequest();
        request.setPatientId(patientId);
        request.setName("Plan A");
        request.setStartDate(LocalDate.of(2026, 6, 10));
        request.setEndDate(LocalDate.of(2026, 6, 1));

        assertThatThrownBy(() -> treatmentPlansService.createTreatmentPlan(request))
            .isInstanceOf(BadRequestException.class)
            .hasMessageContaining("end_date cannot be before start_date");
    }

    @Test
    void createShouldThrowWhenPatientIsMissing() {
        UUID patientId = UUID.randomUUID();
        when(patientDao.findById(patientId)).thenReturn(Optional.empty());

        CreateTreatmentPlanRequest request = new CreateTreatmentPlanRequest();
        request.setPatientId(patientId);
        request.setName("Plan Missing");
        request.setStartDate(LocalDate.of(2026, 6, 10));

        assertThatThrownBy(() -> treatmentPlansService.createTreatmentPlan(request))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("Patient");
    }

    @Test
    void updateStatusShouldRejectTransitionFromCompleted() {
        UUID id = UUID.randomUUID();
        TreatmentPlan plan = new TreatmentPlan();
        plan.setId(id);
        plan.setName("Plan B");
        plan.setStatus(TreatmentPlanStatus.COMPLETED);
        plan.setCreatedAt(Instant.now());
        when(treatmentPlanDao.findById(id)).thenReturn(Optional.of(plan));

        UpdateTreatmentPlanStatusRequest request = new UpdateTreatmentPlanStatusRequest();
        request.setStatus(TreatmentPlanStatus.ACTIVE);

        assertThatThrownBy(() -> treatmentPlansService.updateTreatmentPlanStatus(id, request))
            .isInstanceOf(BadRequestException.class)
            .hasMessageContaining("completed treatment plan");
    }

    @Test
    void updateStatusShouldThrowWhenPlanIsMissing() {
        UUID id = UUID.randomUUID();
        when(treatmentPlanDao.findById(id)).thenReturn(Optional.empty());

        UpdateTreatmentPlanStatusRequest request = new UpdateTreatmentPlanStatusRequest();
        request.setStatus(TreatmentPlanStatus.COMPLETED);

        assertThatThrownBy(() -> treatmentPlansService.updateTreatmentPlanStatus(id, request))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("Treatment plan");
    }
}
