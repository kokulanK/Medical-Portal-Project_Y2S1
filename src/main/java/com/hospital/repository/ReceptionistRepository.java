package com.hospital.repository;

import com.hospital.model.Receptionist;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReceptionistRepository extends JpaRepository<Receptionist, Long> {
    Optional<Receptionist> findByEmail(String email);
    boolean existsByEmail(String email);
    List<Receptionist> findByApprovedFalse();
    long countByApproved(boolean approved);

    @Query("SELECT r FROM Receptionist r WHERE " +
            "LOWER(r.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(r.email) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Receptionist> findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
            @Param("search") String search1,
            @Param("search") String search2,
            Pageable pageable);
}