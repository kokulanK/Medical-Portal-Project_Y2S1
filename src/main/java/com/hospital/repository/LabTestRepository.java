package com.hospital.repository;

import com.hospital.model.LabTest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LabTestRepository extends JpaRepository<LabTest, Long> {
    List<LabTest> findAllByOrderByRequestedAtDesc();
    List<LabTest> findAllByOrderByRequestedAtAsc();

    // For patient-specific queries
    List<LabTest> findByAppointment_Patient_IdOrderByRequestedAtDesc(Long patientId);

    // For doctor-specific queries
    List<LabTest> findByAppointment_Doctor_IdOrderByRequestedAtDesc(Long doctorId);

}