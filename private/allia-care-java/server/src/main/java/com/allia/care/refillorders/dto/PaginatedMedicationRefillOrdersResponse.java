package com.allia.care.refillorders.dto;

import java.util.List;

public record PaginatedMedicationRefillOrdersResponse(
    List<MedicationRefillOrderResponse> data,
    long total,
    int page,
    int limit,
    int totalPages
) {
}
