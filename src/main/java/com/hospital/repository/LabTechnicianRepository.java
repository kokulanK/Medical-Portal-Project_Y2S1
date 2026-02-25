package com.hospital.repository;

import com.hospital.model.LabTechnician;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface LabTechnicianRepository extends JpaRepository<LabTechnician, Long> {
    Optional<LabTechnician> findByEmail(String email);
    boolean existsByEmail(String email);
    List<LabTechnician> findByApprovedFalse();
    long countByApproved(boolean approved);

    @Query("SELECT COUNT(l) FROM LabTechnician l WHERE l.approved = false")
    long countPendingApprovals();
}