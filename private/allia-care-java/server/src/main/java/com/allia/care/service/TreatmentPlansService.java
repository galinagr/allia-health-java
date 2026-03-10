package com.allia.care.service;

import com.allia.care.treatmentplans.dto.CreateTreatmentPlanRequest;
import com.allia.care.treatmentplans.dto.PaginatedTreatmentPlansResponse;
import com.allia.care.treatmentplans.dto.TreatmentPlanResponse;
import com.allia.care.treatmentplans.dto.UpdateTreatmentPlanStatusRequest;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface TreatmentPlansService {

    TreatmentPlanResponse createTreatmentPlan(CreateTreatmentPlanRequest request);

    TreatmentPlanResponse updateTreatmentPlanStatus(UUID id, UpdateTreatmentPlanStatusRequest request);

    PaginatedTreatmentPlansResponse listByPatient(UUID patientId, Pageable pageable);
}
