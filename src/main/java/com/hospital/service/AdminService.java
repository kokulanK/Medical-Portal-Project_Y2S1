package com.hospital.service;

import com.hospital.model.Doctor;
import com.hospital.model.Receptionist;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.ReceptionistRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AdminService {
    private final DoctorRepository doctorRepository;
    private final ReceptionistRepository receptionistRepository;

    @Autowired
    public AdminService(DoctorRepository doctorRepository, ReceptionistRepository receptionistRepository) {
        this.doctorRepository = doctorRepository;
        this.receptionistRepository = receptionistRepository;
    }

    // Doctor methods
    public void approveDoctor(Long doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found"));
        doctor.setApproved(true);
        doctorRepository.save(doctor);
    }

    public void deleteDoctor(Long doctorId) {
        doctorRepository.deleteById(doctorId);
    }

    // Receptionist methods
    public void approveReceptionist(Long receptionistId) {
        Receptionist receptionist = receptionistRepository.findById(receptionistId)
                .orElseThrow(() -> new IllegalArgumentException("Receptionist not found"));
        receptionist.setApproved(true);
        receptionistRepository.save(receptionist);
    }

    public void deleteReceptionist(Long receptionistId) {
        receptionistRepository.deleteById(receptionistId);
    }
}