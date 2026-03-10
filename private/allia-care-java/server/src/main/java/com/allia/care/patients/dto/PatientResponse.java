package com.allia.care.patients.dto;

import com.allia.care.patients.Patient;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record PatientResponse(
    UUID id,
    @JsonProperty("first_name") String firstName,
    @JsonProperty("last_name") String lastName,
    @JsonProperty("date_of_birth") LocalDate dateOfBirth,
    @JsonProperty("created_at") Instant createdAt
) {
    public static PatientResponse from(Patient p) {
        return new PatientResponse(
            p.getId(),
            p.getFirstName(),
            p.getLastName(),
            p.getDateOfBirth(),
            p.getCreatedAt()
        );
    }
}
