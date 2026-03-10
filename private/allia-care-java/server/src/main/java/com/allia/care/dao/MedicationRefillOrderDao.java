package com.allia.care.dao;

import com.allia.care.refillorders.MedicationRefillOrder;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MedicationRefillOrderDao extends JpaRepository<MedicationRefillOrder, UUID>, JpaSpecificationExecutor<MedicationRefillOrder> {
}
