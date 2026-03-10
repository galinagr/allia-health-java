package com.allia.care.controller;

import com.allia.care.common.AppConstants;
import com.allia.care.config.auth.CreateTreatmentPlanAuthTemplate;
import com.allia.care.config.auth.ReadPatientAuthTemplate;
import com.allia.care.config.auth.UpdateTreatmentPlanStatusAuthTemplate;
import com.allia.care.service.TreatmentPlansService;
import com.allia.care.treatmentplans.dto.CreateTreatmentPlanRequest;
import com.allia.care.treatmentplans.dto.PaginatedTreatmentPlansResponse;
import com.allia.care.treatmentplans.dto.TreatmentPlanResponse;
import com.allia.care.treatmentplans.dto.UpdateTreatmentPlanStatusRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;

@RestController
@RequestMapping("/treatment-plans")
public class TreatmentPlansController {

    private final TreatmentPlansService treatmentPlansService;

    public TreatmentPlansController(TreatmentPlansService treatmentPlansService) {
        this.treatmentPlansService = treatmentPlansService;
    }

    @PostMapping
    @CreateTreatmentPlanAuthTemplate
    @ResponseStatus(HttpStatus.CREATED)
    public TreatmentPlanResponse createTreatmentPlan(@Valid @RequestBody CreateTreatmentPlanRequest request) {
        return treatmentPlansService.createTreatmentPlan(request);
    }

    @PatchMapping("/{id}/status")
    @UpdateTreatmentPlanStatusAuthTemplate
    public TreatmentPlanResponse updateTreatmentPlanStatus(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateTreatmentPlanStatusRequest request
    ) {
        return treatmentPlansService.updateTreatmentPlanStatus(id, request);
    }

    @GetMapping
    @ReadPatientAuthTemplate
    public PaginatedTreatmentPlansResponse listByPatient(
        @RequestParam(name = "patient_id") UUID patientId,
        @RequestParam(required = false) Integer page,
        @RequestParam(required = false) Integer limit
    ) {
        int resolvedPage = page == null ? AppConstants.DEFAULT_PAGE : page;
        int resolvedLimit = limit == null ? AppConstants.DEFAULT_LIMIT : limit;
        int safePage = Math.max(AppConstants.DEFAULT_PAGE, resolvedPage);
        int safeLimit = Math.min(AppConstants.MAX_LIMIT, Math.max(1, resolvedLimit));
        Pageable pageable = PageRequest.of(safePage - 1, safeLimit, Sort.by(Sort.Direction.DESC, "createdAt"));
        return treatmentPlansService.listByPatient(patientId, pageable);
    }
}
