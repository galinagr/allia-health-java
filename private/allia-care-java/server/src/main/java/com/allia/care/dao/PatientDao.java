package com.allia.care.dao;

import java.util.UUID;

import com.allia.care.patients.Patient;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PatientDao extends JpaRepository<Patient, UUID> {
}
