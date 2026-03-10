package com.allia.care.treatmentplans.dto;

import com.allia.care.treatmentplans.TreatmentPlanStatus;
import jakarta.validation.constraints.NotNull;

public class UpdateTreatmentPlanStatusRequest {

    @NotNull(message = "status is required")
    private TreatmentPlanStatus status;

    public TreatmentPlanStatus getStatus() {
        return status;
    }

    public void setStatus(TreatmentPlanStatus status) {
        this.status = status;
    }
}
