package com.allia.care.controller;

import com.allia.care.common.AppConstants;
import com.allia.care.config.auth.CreatePatientAuthTemplate;
import com.allia.care.config.auth.ReadPatientAuthTemplate;
import com.allia.care.patients.dto.CreatePatientRequest;
import com.allia.care.patients.dto.PaginatedPatientsResponse;
import com.allia.care.patients.dto.PatientResponse;
import com.allia.care.service.PatientsService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/patients")
public class PatientsController {

    private final PatientsService patientsService;

    public PatientsController(PatientsService patientsService) {
        this.patientsService = patientsService;
    }

    @PostMapping
    @CreatePatientAuthTemplate
    @ResponseStatus(HttpStatus.CREATED)
    public PatientResponse createPatient(@Valid @RequestBody CreatePatientRequest request) {
        return patientsService.createPatient(request);
    }

    @GetMapping("/{id}")
    @ReadPatientAuthTemplate
    public PatientResponse getPatientById(@PathVariable UUID id) {
        return patientsService.findPatientById(id);
    }

    @GetMapping
    @ReadPatientAuthTemplate
    public PaginatedPatientsResponse getPatients(
        @RequestParam(required = false) Integer page,
        @RequestParam(required = false) Integer limit
    ) {
        int resolvedPage = page == null ? AppConstants.DEFAULT_PAGE : page;
        int resolvedLimit = limit == null ? AppConstants.DEFAULT_LIMIT : limit;
        int safePage = Math.max(AppConstants.DEFAULT_PAGE, resolvedPage);
        int safeLimit = Math.min(AppConstants.MAX_LIMIT, Math.max(1, resolvedLimit));
        Pageable pageable = PageRequest.of(safePage - 1, safeLimit, Sort.by(Sort.Direction.DESC, "createdAt"));
        return patientsService.findPatients(pageable);
    }
}
