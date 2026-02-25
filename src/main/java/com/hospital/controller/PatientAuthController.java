package com.hospital.controller;

import com.hospital.model.Patient;
import com.hospital.service.PatientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
@RequestMapping("/patient")
public class PatientAuthController {

    @Autowired
    private PatientService patientService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // =======================
    // LOGIN
    // =======================
    @GetMapping("/login")
    public String showLoginPage() {
        return "auth/login";
    }

    // =======================
    // REGISTER
    // =======================
    @GetMapping("/register")
    public String showRegisterPage() {
        return "patient/patient-register";
    }

    @PostMapping("/register")
    public String registerPatient(@ModelAttribute Patient patient,
                                  RedirectAttributes redirectAttributes) {
        try {
            // Check if email is already registered
            if (patientService.emailExists(patient.getEmail())) {
                redirectAttributes.addFlashAttribute("error", "Email already registered!");
                return "redirect:/patient/register";
            }

            // Generate a UUID for patientId if null
            if (patient.getPatientId() == null) {
                patient.setPatientId(UUID.randomUUID().toString());
            }

            // Encode password before saving
            patient.setPassword(passwordEncoder.encode(patient.getPassword()));

            // Save patient using service
            patientService.savePatient(patient);

            redirectAttributes.addFlashAttribute("success", "Registration successful! Please login.");
            return "redirect:/auth/login";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Registration failed: " + e.getMessage());
            return "redirect:/patient/register";
        }
    }
}
