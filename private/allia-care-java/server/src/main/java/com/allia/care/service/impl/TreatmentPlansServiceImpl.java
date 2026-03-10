package com.allia.care.service.impl;

import com.allia.care.common.BadRequestException;
import com.allia.care.common.NotFoundException;
import com.allia.care.dao.PatientDao;
import com.allia.care.dao.TreatmentPlanDao;
import com.allia.care.events.DomainEventPublisher;
import com.allia.care.mapper.TreatmentPlanMapper;
import com.allia.care.patients.Patient;
import com.allia.care.service.TreatmentPlansService;
import com.allia.care.treatmentplans.TreatmentPlan;
import com.allia.care.treatmentplans.TreatmentPlanStatus;
import com.allia.care.treatmentplans.dto.CreateTreatmentPlanRequest;
import com.allia.care.treatmentplans.dto.PaginatedTreatmentPlansResponse;
import com.allia.care.treatmentplans.dto.TreatmentPlanResponse;
import com.allia.care.treatmentplans.dto.UpdateTreatmentPlanStatusRequest;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class TreatmentPlansServiceImpl implements TreatmentPlansService {
    private static final Logger log = LoggerFactory.getLogger(TreatmentPlansServiceImpl.class);

    private final TreatmentPlanDao treatmentPlanDao;
    private final PatientDao patientDao;
    private final DomainEventPublisher domainEventPublisher;
    private final TreatmentPlanMapper treatmentPlanMapper;

    public TreatmentPlansServiceImpl(
        TreatmentPlanDao treatmentPlanDao,
        PatientDao patientDao,
        DomainEventPublisher domainEventPublisher,
        TreatmentPlanMapper treatmentPlanMapper
    ) {
        this.treatmentPlanDao = treatmentPlanDao;
        this.patientDao = patientDao;
        this.domainEventPublisher = domainEventPublisher;
        this.treatmentPlanMapper = treatmentPlanMapper;
    }

    @Override
    public TreatmentPlanResponse createTreatmentPlan(CreateTreatmentPlanRequest request) {
        log.info("Creating treatment plan for patientId={} name={}", request.getPatientId(), request.getName());
        Patient patient = patientDao.findById(request.getPatientId())
            .orElseThrow(() -> new NotFoundException("Patient with ID \"%s\" not found".formatted(request.getPatientId())));

        if (request.getEndDate() != null && request.getEndDate().isBefore(request.getStartDate())) {
            throw new BadRequestException("end_date cannot be before start_date");
        }

        TreatmentPlan plan = treatmentPlanMapper.toEntity(request, patient);
        TreatmentPlan saved = treatmentPlanDao.save(plan);
        domainEventPublisher.publish(
            "treatment-plan.created",
            java.util.Map.of("treatmentPlanId", saved.getId().toString(), "patientId", saved.getPatient().getId().toString())
        );
        return treatmentPlanMapper.toResponse(saved);
    }

    @Override
    public TreatmentPlanResponse updateTreatmentPlanStatus(UUID id, UpdateTreatmentPlanStatusRequest request) {
        log.info("Updating treatment plan status id={} targetStatus={}", id, request.getStatus());
        TreatmentPlan plan = treatmentPlanDao.findById(id)
            .orElseThrow(() -> new NotFoundException("Treatment plan with ID \"%s\" not found".formatted(id)));

        validateTransition(plan.getStatus(), request.getStatus());
        plan.setStatus(request.getStatus());
        TreatmentPlan saved = treatmentPlanDao.save(plan);
        domainEventPublisher.publish(
            "treatment-plan.status-updated",
            java.util.Map.of("treatmentPlanId", saved.getId().toString(), "status", saved.getStatus().name())
        );
        return treatmentPlanMapper.toResponse(saved);
    }

    @Override
    public PaginatedTreatmentPlansResponse listByPatient(UUID patientId, Pageable pageable) {
        patientDao.findById(patientId)
            .orElseThrow(() -> new NotFoundException("Patient with ID \"%s\" not found".formatted(patientId)));

        Page<TreatmentPlan> result = treatmentPlanDao.findByPatientId(patientId, pageable);
        return new PaginatedTreatmentPlansResponse(
            result.getContent().stream().map(treatmentPlanMapper::toResponse).toList(),
            result.getTotalElements(),
            result.getNumber() + 1,
            result.getSize(),
            result.getTotalPages()
        );
    }

    private void validateTransition(TreatmentPlanStatus current, TreatmentPlanStatus target) {
        if (current == target) {
            return;
        }
        if (current == TreatmentPlanStatus.COMPLETED) {
            throw new BadRequestException("Cannot change status of a completed treatment plan");
        }
    }
}
