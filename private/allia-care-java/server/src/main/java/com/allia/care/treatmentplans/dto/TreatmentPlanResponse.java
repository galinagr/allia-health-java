package com.allia.care.treatmentplans.dto;

import com.allia.care.treatmentplans.TreatmentPlan;
import com.allia.care.treatmentplans.TreatmentPlanStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record TreatmentPlanResponse(
    UUID id,
    @JsonProperty("patient_id") UUID patientId,
    String name,
    TreatmentPlanStatus status,
    @JsonProperty("start_date") LocalDate startDate,
    @JsonProperty("end_date") LocalDate endDate,
    @JsonProperty("created_at") Instant createdAt
) {
    public static TreatmentPlanResponse from(TreatmentPlan plan) {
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
