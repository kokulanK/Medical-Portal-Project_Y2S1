package com.hospital.repository;

import com.hospital.model.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByEmail(String email);
    boolean existsByEmail(String email);

    @Query("SELECT p FROM Patient p WHERE " +
            "LOWER(p.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(p.email) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(p.patientId) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Patient> findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrPatientIdContainingIgnoreCase(
            @Param("search") String search1,
            @Param("search") String search2,
            @Param("search") String search3,
            Pageable pageable);
}