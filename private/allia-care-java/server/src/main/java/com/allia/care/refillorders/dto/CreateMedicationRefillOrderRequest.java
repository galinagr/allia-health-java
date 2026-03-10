package com.allia.care.refillorders.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.UUID;

public class CreateMedicationRefillOrderRequest {

    @NotNull(message = "treatment_plan_id is required")
    @JsonProperty("treatment_plan_id")
    private UUID treatmentPlanId;

    @NotNull(message = "requested_date is required")
    @JsonProperty("requested_date")
    private LocalDate requestedDate;

    public UUID getTreatmentPlanId() {
        return treatmentPlanId;
    }

    public void setTreatmentPlanId(UUID treatmentPlanId) {
        this.treatmentPlanId = treatmentPlanId;
    }

    public LocalDate getRequestedDate() {
        return requestedDate;
    }

    public void setRequestedDate(LocalDate requestedDate) {
        this.requestedDate = requestedDate;
    }
}
