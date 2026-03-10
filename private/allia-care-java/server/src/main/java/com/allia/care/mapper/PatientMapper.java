package com.allia.care.mapper;

import com.allia.care.patients.Patient;
import com.allia.care.patients.dto.CreatePatientRequest;
import com.allia.care.patients.dto.PatientResponse;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class PatientMapper {

    public Patient toEntity(CreatePatientRequest request) {
        Patient patient = new Patient();
        patient.setId(UUID.randomUUID());
        patient.setFirstName(request.getFirstName());
        patient.setLastName(request.getLastName());
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setCreatedAt(Instant.now());
        return patient;
    }

    public PatientResponse toResponse(Patient patient) {
        return new PatientResponse(
            patient.getId(),
            patient.getFirstName(),
            patient.getLastName(),
            patient.getDateOfBirth(),
            patient.getCreatedAt()
        );
    }
}
