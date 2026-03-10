package com.allia.care.treatmentplans.dto;

import java.util.List;

public record PaginatedTreatmentPlansResponse(
    List<TreatmentPlanResponse> data,
    long total,
    int page,
    int limit,
    int totalPages
) {
}
