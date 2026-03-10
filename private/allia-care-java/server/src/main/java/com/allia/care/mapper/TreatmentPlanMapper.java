package com.allia.care.mapper;

import com.allia.care.patients.Patient;
import com.allia.care.treatmentplans.TreatmentPlan;
import com.allia.care.treatmentplans.TreatmentPlanStatus;
import com.allia.care.treatmentplans.dto.CreateTreatmentPlanRequest;
import com.allia.care.treatmentplans.dto.TreatmentPlanResponse;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class TreatmentPlanMapper {

    public TreatmentPlan toEntity(CreateTreatmentPlanRequest request, Patient patient) {
        TreatmentPlan plan = new TreatmentPlan();
        plan.setId(UUID.randomUUID());
        plan.setPatient(patient);
        plan.setName(request.getName());
        plan.setStatus(TreatmentPlanStatus.ACTIVE);
        plan.setStartDate(request.getStartDate());
        plan.setEndDate(request.getEndDate());
        plan.setCreatedAt(Instant.now());
        return plan;
    }

    public TreatmentPlanResponse toResponse(TreatmentPlan plan) {
        return new TreatmentPlanResponse(
            plan.getId(),
            plan.getPatient().getId(),
            plan.getName(),
            plan.getStatus(),
            plan.getStartDate(),
            plan.getEndDate(),
            plan.getCreatedAt()
        );
    }
}
