package com.hospital.service;

import com.hospital.model.Doctor;
import com.hospital.model.Patient;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.PatientRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;

    public CustomUserDetailsService(DoctorRepository doctorRepository,
                                    PatientRepository patientRepository) {
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {

        // 🔹 Try Doctor login first
        Doctor doctor = doctorRepository.findByEmail(email).orElse(null);
        if (doctor != null) {
            if (!doctor.isApproved()) {
                throw new UsernameNotFoundException("Doctor account not approved yet.");
            }
            return User.builder()
                    .username(doctor.getEmail())
                    .password(doctor.getPassword())
                    .roles("DOCTOR")
                    .build();
        }

        // 🔹 If not doctor, check if it's a Patient
        Patient patient = patientRepository.findByEmail(email).orElse(null);
        if (patient != null) {
            return User.builder()
                    .username(patient.getEmail())
                    .password(patient.getPassword())
                    .roles("PATIENT")
                    .build();
        }

        // 🔹 If neither doctor nor patient found
        throw new UsernameNotFoundException("No user found with email: " + email);
    }
}
