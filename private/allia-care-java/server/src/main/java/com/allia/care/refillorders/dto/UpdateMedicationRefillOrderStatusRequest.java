package com.allia.care.refillorders.dto;

import com.allia.care.refillorders.RefillOrderStatus;
import jakarta.validation.constraints.NotNull;

public class UpdateMedicationRefillOrderStatusRequest {

    @NotNull(message = "status is required")
    private RefillOrderStatus status;

    public RefillOrderStatus getStatus() {
        return status;
    }

    public void setStatus(RefillOrderStatus status) {
        this.status = status;
    }
}
