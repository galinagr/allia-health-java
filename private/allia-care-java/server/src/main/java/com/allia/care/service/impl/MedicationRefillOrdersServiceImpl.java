package com.allia.care.service.impl;

import com.allia.care.common.BadRequestException;
import com.allia.care.common.NotFoundException;
import com.allia.care.dao.MedicationRefillOrderDao;
import com.allia.care.dao.TreatmentPlanDao;
import com.allia.care.events.DomainEventPublisher;
import com.allia.care.refillorders.MedicationRefillOrder;
import com.allia.care.refillorders.RefillOrderStatus;
import com.allia.care.refillorders.dto.CreateMedicationRefillOrderRequest;
import com.allia.care.refillorders.dto.MedicationRefillOrderResponse;
import com.allia.care.refillorders.dto.PaginatedMedicationRefillOrdersResponse;
import com.allia.care.refillorders.dto.UpdateMedicationRefillOrderStatusRequest;
import com.allia.care.service.MedicationRefillOrdersService;
import com.allia.care.treatmentplans.TreatmentPlan;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

@Service
public class MedicationRefillOrdersServiceImpl implements MedicationRefillOrdersService {

    private final MedicationRefillOrderDao refillOrderDao;
    private final TreatmentPlanDao treatmentPlanDao;
    private final DomainEventPublisher domainEventPublisher;

    public MedicationRefillOrdersServiceImpl(
        MedicationRefillOrderDao refillOrderDao,
        TreatmentPlanDao treatmentPlanDao,
        DomainEventPublisher domainEventPublisher
    ) {
        this.refillOrderDao = refillOrderDao;
        this.treatmentPlanDao = treatmentPlanDao;
        this.domainEventPublisher = domainEventPublisher;
    }

    @Override
    public MedicationRefillOrderResponse create(CreateMedicationRefillOrderRequest request) {
        TreatmentPlan plan = treatmentPlanDao.findById(request.getTreatmentPlanId())
            .orElseThrow(() -> new NotFoundException("Treatment plan with ID \"%s\" not found".formatted(request.getTreatmentPlanId())));

        MedicationRefillOrder order = new MedicationRefillOrder();
        order.setId(UUID.randomUUID());
        order.setTreatmentPlan(plan);
        order.setRequestedDate(request.getRequestedDate());
        order.setStatus(RefillOrderStatus.REQUESTED);
        order.setCreatedAt(Instant.now());
        MedicationRefillOrder saved = refillOrderDao.save(order);

        domainEventPublisher.publish(
            "refill-order.created",
            java.util.Map.of("refillOrderId", saved.getId().toString(), "treatmentPlanId", saved.getTreatmentPlan().getId().toString())
        );

        return MedicationRefillOrderResponse.from(saved);
    }

    @Override
    public MedicationRefillOrderResponse getById(UUID id) {
        MedicationRefillOrder order = refillOrderDao.findById(id)
            .orElseThrow(() -> new NotFoundException("Medication refill order with ID \"%s\" not found".formatted(id)));
        return MedicationRefillOrderResponse.from(order);
    }

    @Override
    public PaginatedMedicationRefillOrdersResponse list(
        UUID treatmentPlanId,
        RefillOrderStatus status,
        LocalDate requestedFrom,
        LocalDate requestedTo,
        Pageable pageable
    ) {
        if (requestedFrom != null && requestedTo != null && requestedTo.isBefore(requestedFrom)) {
            throw new BadRequestException("requested_to cannot be before requested_from");
        }

        Specification<MedicationRefillOrder> spec = Specification.where(null);
        if (treatmentPlanId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("treatmentPlan").get("id"), treatmentPlanId));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (requestedFrom != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("requestedDate"), requestedFrom));
        }
        if (requestedTo != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("requestedDate"), requestedTo));
        }

        Page<MedicationRefillOrder> result = refillOrderDao.findAll(spec, pageable);
        return new PaginatedMedicationRefillOrdersResponse(
            result.getContent().stream().map(MedicationRefillOrderResponse::from).toList(),
            result.getTotalElements(),
            result.getNumber() + 1,
            result.getSize(),
            result.getTotalPages()
        );
    }

    @Override
    public MedicationRefillOrderResponse updateStatus(UUID id, UpdateMedicationRefillOrderStatusRequest request) {
        MedicationRefillOrder order = refillOrderDao.findById(id)
            .orElseThrow(() -> new NotFoundException("Medication refill order with ID \"%s\" not found".formatted(id)));

        if (order.getStatus() == RefillOrderStatus.COMPLETED || order.getStatus() == RefillOrderStatus.CANCELLED) {
            throw new BadRequestException("Cannot change status of completed/cancelled refill order");
        }
        order.setStatus(request.getStatus());
        MedicationRefillOrder saved = refillOrderDao.save(order);

        domainEventPublisher.publish(
            "refill-order.status-updated",
            java.util.Map.of("refillOrderId", saved.getId().toString(), "status", saved.getStatus().name())
        );

        return MedicationRefillOrderResponse.from(saved);
    }
}
