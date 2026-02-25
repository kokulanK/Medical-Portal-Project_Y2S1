package com.hospital.repository;

import com.hospital.model.Doctor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    Optional<Doctor> findByEmail(String email);
    List<Doctor> findByApproved(boolean approved);
    List<Doctor> findByApprovedFalse();
    boolean existsByEmail(String email);
    boolean existsByLicenseNumber(String licenseNumber);
    long countByApproved(boolean approved);

    @Query("SELECT d FROM Doctor d WHERE " +
            "LOWER(d.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(d.specialization) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(d.email) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Doctor> findByFullNameContainingIgnoreCaseOrSpecializationContainingIgnoreCaseOrEmailContainingIgnoreCase(
            @Param("search") String search1,
            @Param("search") String search2,
            @Param("search") String search3,
            Pageable pageable);
}