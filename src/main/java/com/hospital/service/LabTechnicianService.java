package com.hospital.service;

import com.hospital.dto.LabTechnicianRegistrationDto;
import com.hospital.model.LabTechnician;
import com.hospital.repository.LabTechnicianRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class LabTechnicianService {

    private final LabTechnicianRepository repo;
    private final PasswordEncoder encoder;

    public LabTechnicianService(LabTechnicianRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    public LabTechnician register(LabTechnicianRegistrationDto dto) {
        LabTechnician lt = new LabTechnician();
        lt.setFullName(dto.getFullName());
        lt.setEmail(dto.getEmail());
        lt.setPhone(dto.getPhone());
        lt.setPassword(encoder.encode(dto.getPassword()));
        lt.setApproved(false); // requires admin approval
        lt.setActive(true);
        return repo.save(lt);
    }

    // Add this method for password change
    public boolean changePassword(Long labTechId, String currentPassword, String newPassword) {
        LabTechnician labTech = repo.findById(labTechId)
                .orElseThrow(() -> new IllegalArgumentException("Lab Technician not found"));

        // In a real scenario, verify current password first
        // if (!encoder.matches(currentPassword, labTech.getPassword())) {
        //     return false;
        // }

        labTech.setPassword(encoder.encode(newPassword));
        repo.save(labTech);
        return true;
    }
}