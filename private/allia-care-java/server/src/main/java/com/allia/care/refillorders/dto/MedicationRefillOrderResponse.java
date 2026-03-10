package com.allia.care.refillorders.dto;

import com.allia.care.refillorders.MedicationRefillOrder;
import com.allia.care.refillorders.RefillOrderStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record MedicationRefillOrderResponse(
    UUID id,
    @JsonProperty("treatment_plan_id") UUID treatmentPlanId,
    @JsonProperty("requested_date") LocalDate requestedDate,
    RefillOrderStatus status,
    @JsonProperty("created_at") Instant createdAt
) {
    public static MedicationRefillOrderResponse from(MedicationRefillOrder order) {
        return new MedicationRefillOrderResponse(
            order.getId(),
            order.getTreatmentPlan().getId(),
            order.getRequestedDate(),
            order.getStatus(),
            order.getCreatedAt()
        );
    }
}
