package com.allia.care.service;

import com.allia.care.patients.dto.CreatePatientRequest;
import com.allia.care.patients.dto.PaginatedPatientsResponse;
import com.allia.care.patients.dto.PatientResponse;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface PatientsService {

    PatientResponse createPatient(CreatePatientRequest request);

    PatientResponse findPatientById(UUID id);

    PaginatedPatientsResponse findPatients(Pageable pageable);
}
