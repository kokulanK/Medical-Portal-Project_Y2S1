package com.hospital.service;

import com.hospital.dto.DoctorRegistrationDto;
import com.hospital.model.Doctor;
import com.hospital.repository.DoctorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class DoctorService {
    private final DoctorRepository doctorRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public DoctorService(DoctorRepository doctorRepository,
                         PasswordEncoder passwordEncoder) {
        this.doctorRepository = doctorRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** ---------------- REGISTER ---------------- */
    public Doctor registerDoctor(DoctorRegistrationDto dto) {
        Doctor doctor = new Doctor();
        doctor.setFullName(dto.getFullName());
        doctor.setEmail(dto.getEmail());
        doctor.setPassword(passwordEncoder.encode(dto.getPassword()));
        doctor.setSpecialization(dto.getSpecialization());
        doctor.setLicenseNumber(dto.getLicenseNumber());
        doctor.setPhone(dto.getPhone());
        doctor.setAddress(dto.getAddress());
        doctor.setQualifications(dto.getQualifications());
        doctor.setHospitalAffiliation(dto.getHospitalAffiliation());
        doctor.setApproved(false);
        return doctorRepository.save(doctor);
    }

    /** ---------------- UPDATE PROFILE ---------------- */
    public void updateDoctorProfile(Long doctorId, Doctor updatedDoctor) {
        Doctor existing = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found"));

        existing.setFullName(updatedDoctor.getFullName());
        existing.setPhone(updatedDoctor.getPhone());
        existing.setAddress(updatedDoctor.getAddress());
        existing.setQualifications(updatedDoctor.getQualifications());
        existing.setHospitalAffiliation(updatedDoctor.getHospitalAffiliation());

        doctorRepository.save(existing);
    }

    /** ---------------- CHANGE PASSWORD ---------------- */
    public boolean changePassword(Long doctorId, String currentPassword, String newPassword) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found"));

        if (!passwordEncoder.matches(currentPassword, doctor.getPassword())) {
            return false; // current password incorrect
        }

        doctor.setPassword(passwordEncoder.encode(newPassword));
        doctorRepository.save(doctor);
        return true;
    }

    /** ---------------- SEND RESET EMAIL ---------------- */
    public void sendPasswordResetEmail(String email) {
        // For now, just logs it (replace with JavaMailSender if needed)
        System.out.println("Password reset email sent to: " + email);
    }
}
