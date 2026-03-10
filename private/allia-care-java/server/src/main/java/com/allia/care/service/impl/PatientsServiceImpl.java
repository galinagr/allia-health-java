package com.allia.care.service.impl;

import com.allia.care.common.NotFoundException;
import com.allia.care.common.AppConstants;
import com.allia.care.dao.PatientDao;
import com.allia.care.events.DomainEventPublisher;
import com.allia.care.patients.Patient;
import com.allia.care.patients.dto.CreatePatientRequest;
import com.allia.care.patients.dto.PaginatedPatientsResponse;
import com.allia.care.patients.dto.PatientResponse;
import com.allia.care.service.PatientsService;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class PatientsServiceImpl implements PatientsService {
    private static final Logger log = LoggerFactory.getLogger(PatientsServiceImpl.class);

    private final PatientDao patientDao;
    private final DomainEventPublisher domainEventPublisher;

    public PatientsServiceImpl(PatientDao patientDao, DomainEventPublisher domainEventPublisher) {
        this.patientDao = patientDao;
        this.domainEventPublisher = domainEventPublisher;
    }

    @Override
    @CacheEvict(cacheNames = {AppConstants.CACHE_PATIENT_BY_ID, AppConstants.CACHE_PATIENT_LIST}, allEntries = true)
    public PatientResponse createPatient(final CreatePatientRequest request) {
        log.info("Creating patient firstName={} lastName={}", request.getFirstName(), request.getLastName());
        Patient patient = new Patient();
        patient.setId(UUID.randomUUID());
        patient.setFirstName(request.getFirstName());
        patient.setLastName(request.getLastName());
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setCreatedAt(Instant.now());
        Patient saved = patientDao.save(patient);
        domainEventPublisher.publish(
            "patient.created",
            java.util.Map.of("patientId", saved.getId().toString(), "firstName", saved.getFirstName())
        );
        return PatientResponse.from(saved);
    }

    @Override
    @Cacheable(cacheNames = AppConstants.CACHE_PATIENT_BY_ID, key = "#id")
    public PatientResponse findPatientById(final UUID id) {
        log.info("Fetching patient id={}", id);
        return patientDao.findById(id)
            .map(PatientResponse::from)
            .orElseThrow(() -> new NotFoundException("Patient with ID \"%s\" not found".formatted(id)));
    }

    @Override
    @Cacheable(
        cacheNames = AppConstants.CACHE_PATIENT_LIST,
        key = "T(String).valueOf(#pageable.pageNumber).concat(':').concat(T(String).valueOf(#pageable.pageSize))"
    )
    public PaginatedPatientsResponse findPatients(final Pageable pageable) {
        int requestedPage = pageable.getPageNumber() + 1;
        int requestedLimit = pageable.getPageSize();
        int safePage = Math.max(AppConstants.DEFAULT_PAGE, requestedPage);
        int safeLimit = Math.min(AppConstants.MAX_LIMIT, Math.max(1, requestedLimit));
        Pageable safePageable = PageRequest.of(safePage - 1, safeLimit, Sort.by(Sort.Direction.DESC, "createdAt"));
        log.info("Listing patients page={} limit={}", safePage, safeLimit);
        Page<Patient> result = patientDao.findAll(safePageable);
        return new PaginatedPatientsResponse(
            result.getContent().stream().map(PatientResponse::from).toList(),
            result.getTotalElements(),
            safePage,
            safeLimit,
            result.getTotalPages()
        );
    }
}
