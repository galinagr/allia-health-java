package com.allia.care.patients.dto;

import java.util.List;

public record PaginatedPatientsResponse(
    List<PatientResponse> data,
    long total,
    int page,
    int limit,
    int totalPages
) {
}
