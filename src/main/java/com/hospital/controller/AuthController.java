package com.hospital.controller;

import com.hospital.dto.DoctorRegistrationDto;
import com.hospital.repository.DoctorRepository;
import com.hospital.service.DoctorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/auth")
public class AuthController {
    private final DoctorRepository doctorRepository;
    private final DoctorService doctorService;

    @Autowired
    public AuthController(DoctorRepository doctorRepository,
                          DoctorService doctorService) {
        this.doctorRepository = doctorRepository;
        this.doctorService = doctorService;
    }

    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        if (!model.containsAttribute("doctor")) {
            model.addAttribute("doctor", new DoctorRegistrationDto());
        }
        return "auth/register";
    }

    @PostMapping("/register")
    public String registerDoctor(@ModelAttribute("doctor") @Valid DoctorRegistrationDto dto,
                                 BindingResult result,
                                 RedirectAttributes redirectAttributes) {
        // Check for validation errors
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.doctor", result);
            redirectAttributes.addFlashAttribute("doctor", dto);
            return "redirect:/auth/register";
        }

        // Check for existing email
        if (doctorRepository.existsByEmail(dto.getEmail())) {
            result.rejectValue("email", "error.doctor", "Email already registered");
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.doctor", result);
            redirectAttributes.addFlashAttribute("doctor", dto);
            return "redirect:/auth/register";
        }

        // Check for existing license number
        if (doctorRepository.existsByLicenseNumber(dto.getLicenseNumber())) {
            result.rejectValue("licenseNumber", "error.doctor", "License number already registered");
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.doctor", result);
            redirectAttributes.addFlashAttribute("doctor", dto);
            return "redirect:/auth/register";
        }

        // Check password match
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "error.doctor", "Passwords do not match");
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.doctor", result);
            redirectAttributes.addFlashAttribute("doctor", dto);
            return "redirect:/auth/register";
        }

        doctorService.registerDoctor(dto);
        return "redirect:/auth/login?registered";
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordForm() {
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String processForgotPassword(@RequestParam String email) {
        doctorService.sendPasswordResetEmail(email);
        return "redirect:/auth/login?reset_sent";
    }
}