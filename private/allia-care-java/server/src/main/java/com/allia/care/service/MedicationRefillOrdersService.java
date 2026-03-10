package com.allia.care.service;

import com.allia.care.refillorders.RefillOrderStatus;
import com.allia.care.refillorders.dto.CreateMedicationRefillOrderRequest;
import com.allia.care.refillorders.dto.MedicationRefillOrderResponse;
import com.allia.care.refillorders.dto.PaginatedMedicationRefillOrdersResponse;
import com.allia.care.refillorders.dto.UpdateMedicationRefillOrderStatusRequest;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface MedicationRefillOrdersService {
    MedicationRefillOrderResponse create(CreateMedicationRefillOrderRequest request);

    MedicationRefillOrderResponse getById(UUID id);

    PaginatedMedicationRefillOrdersResponse list(UUID treatmentPlanId, RefillOrderStatus status, LocalDate requestedFrom, LocalDate requestedTo, Pageable pageable);

    MedicationRefillOrderResponse updateStatus(UUID id, UpdateMedicationRefillOrderStatusRequest request);
}
