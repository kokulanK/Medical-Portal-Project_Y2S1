package com.hospital.service;

import com.hospital.dto.ReceptionistRegistrationDto;
import com.hospital.model.Receptionist;
import com.hospital.repository.ReceptionistRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class ReceptionistService {

    @Autowired
    private ReceptionistRepository receptionistRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public Receptionist registerReceptionist(ReceptionistRegistrationDto dto) {
        Receptionist rec = new Receptionist();
        rec.setFullName(dto.getFullName());
        rec.setEmail(dto.getEmail());
        rec.setPhone(dto.getPhone());
        rec.setAddress(dto.getAddress());
        rec.setPassword(passwordEncoder.encode(dto.getPassword()));
        rec.setActive(true);
        rec.setApproved(false); // Require admin approval before login
        return receptionistRepository.save(rec);
    }
}
