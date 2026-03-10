package com.allia.care.controller;

import com.allia.care.common.AppConstants;
import com.allia.care.config.auth.CreateRefillOrderAuthTemplate;
import com.allia.care.config.auth.ReadRefillOrderAuthTemplate;
import com.allia.care.config.auth.UpdateRefillOrderStatusAuthTemplate;
import com.allia.care.refillorders.RefillOrderStatus;
import com.allia.care.refillorders.dto.CreateMedicationRefillOrderRequest;
import com.allia.care.refillorders.dto.MedicationRefillOrderResponse;
import com.allia.care.refillorders.dto.PaginatedMedicationRefillOrdersResponse;
import com.allia.care.refillorders.dto.UpdateMedicationRefillOrderStatusRequest;
import com.allia.care.service.MedicationRefillOrdersService;
import jakarta.validation.Valid;
import java.time.LocalDate;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/medication-refill-orders")
public class MedicationRefillOrdersController {

    private final MedicationRefillOrdersService refillOrdersService;

    public MedicationRefillOrdersController(MedicationRefillOrdersService refillOrdersService) {
        this.refillOrdersService = refillOrdersService;
    }

    @PostMapping
    @CreateRefillOrderAuthTemplate
    @ResponseStatus(HttpStatus.CREATED)
    public MedicationRefillOrderResponse create(@Valid @RequestBody CreateMedicationRefillOrderRequest request) {
        return refillOrdersService.create(request);
    }

    @GetMapping("/{id}")
    @ReadRefillOrderAuthTemplate
    public MedicationRefillOrderResponse getById(@PathVariable UUID id) {
        return refillOrdersService.getById(id);
    }

    @GetMapping
    @ReadRefillOrderAuthTemplate
    public PaginatedMedicationRefillOrdersResponse list(
        @RequestParam(name = "treatment_plan_id", required = false) UUID treatmentPlanId,
        @RequestParam(required = false) RefillOrderStatus status,
        @RequestParam(name = "requested_from", required = false) LocalDate requestedFrom,
        @RequestParam(name = "requested_to", required = false) LocalDate requestedTo,
        @RequestParam(required = false) Integer page,
        @RequestParam(required = false) Integer limit
    ) {
        int resolvedPage = page == null ? AppConstants.DEFAULT_PAGE : page;
        int resolvedLimit = limit == null ? AppConstants.DEFAULT_LIMIT : limit;
        int safePage = Math.max(AppConstants.DEFAULT_PAGE, resolvedPage);
        int safeLimit = Math.min(AppConstants.MAX_LIMIT, Math.max(1, resolvedLimit));
        Pageable pageable = PageRequest.of(safePage - 1, safeLimit, Sort.by(Sort.Direction.DESC, "createdAt"));
        return refillOrdersService.list(treatmentPlanId, status, requestedFrom, requestedTo, pageable);
    }

    @PatchMapping("/{id}/status")
    @UpdateRefillOrderStatusAuthTemplate
    public MedicationRefillOrderResponse updateStatus(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateMedicationRefillOrderStatusRequest request
    ) {
        return refillOrdersService.updateStatus(id, request);
    }
}
