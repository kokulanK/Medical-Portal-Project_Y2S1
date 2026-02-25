package com.hospital.repository;

import com.hospital.model.Availability;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {

    // Fetch slots for a specific doctor
    List<Availability> findByDoctorId(Long doctorId);

    // Fetch all slots (optional)
    List<Availability> findAll();

    // Fetch future slots from today onwards
    List<Availability> findByDateGreaterThanEqual(LocalDate date);

    // Fetch future slots for a specific doctor
    List<Availability> findByDoctorIdAndDateGreaterThanEqual(Long doctorId, LocalDate date);
}
