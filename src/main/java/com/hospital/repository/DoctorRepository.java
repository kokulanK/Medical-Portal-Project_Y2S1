package com.hospital.repository;

import com.hospital.model.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    Optional<Doctor> findByEmail(String email);
    List<Doctor> findByApproved(boolean approved);
    List<Doctor> findByApprovedFalse();
    boolean existsByEmail(String email);
    boolean existsByLicenseNumber(String licenseNumber);
}