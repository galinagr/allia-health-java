package com.allia.care.dao;

import java.util.UUID;

import com.allia.care.treatmentplans.TreatmentPlan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TreatmentPlanDao extends JpaRepository<TreatmentPlan, UUID> {
    Page<TreatmentPlan> findByPatientId(UUID patientId, Pageable pageable);
}
