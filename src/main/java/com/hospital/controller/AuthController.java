package com.hospital.controller;

import com.hospital.dto.DoctorRegistrationDto;
import com.hospital.dto.ReceptionistRegistrationDto;
import com.hospital.dto.LabTechnicianRegistrationDto;
import com.hospital.model.Doctor;
import com.hospital.model.Patient;
import com.hospital.model.Receptionist;
import com.hospital.model.LabTechnician;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.PatientRepository;
import com.hospital.repository.ReceptionistRepository;
import com.hospital.repository.LabTechnicianRepository;
import com.hospital.service.DoctorService;
import com.hospital.service.ReceptionistService;
import com.hospital.service.LabTechnicianService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;
import java.util.UUID;

@Controller
@RequestMapping("/auth")
public class AuthController {
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final DoctorService doctorService;
    private final PasswordEncoder passwordEncoder;
    private final ReceptionistRepository receptionistRepository;
    private final ReceptionistService receptionistService;
    private final LabTechnicianRepository labTechnicianRepository;
    private final LabTechnicianService labTechnicianService;

    @Autowired
    public AuthController(DoctorRepository doctorRepository,
                          PatientRepository patientRepository,
                          DoctorService doctorService,
                          PasswordEncoder passwordEncoder,
                          ReceptionistRepository receptionistRepository,
                          ReceptionistService receptionistService,
                          LabTechnicianRepository labTechnicianRepository,
                          LabTechnicianService labTechnicianService) {
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.doctorService = doctorService;
        this.passwordEncoder = passwordEncoder;
        this.receptionistRepository = receptionistRepository;
        this.receptionistService = receptionistService;
        this.labTechnicianRepository = labTechnicianRepository;
        this.labTechnicianService = labTechnicianService;
    }

    // LOGIN
    @GetMapping("/login")
    public String login(@RequestParam(value = "message", required = false) String message,
                        @RequestParam(value = "messageType", required = false) String messageType,
                        @RequestParam(value = "success", required = false) String success, // ✅ Added success param
                        Model model) {

        if (message != null) {
            model.addAttribute("message", message);
            model.addAttribute("messageType", messageType);
        }

        // ✅ Display success message after successful login
        if (success != null) {
            model.addAttribute("message", success);
            model.addAttribute("messageType", "success");
        }

        return "auth/login";
    }

    // DOCTOR REGISTRATION
    @GetMapping("/register")
    public String registerForm(Model model) {
        if (!model.containsAttribute("doctor")) {
            model.addAttribute("doctor", new DoctorRegistrationDto());
        }
        return "auth/register";
    }

    @PostMapping("/register")
    public String registerDoctor(@ModelAttribute("doctor") @Valid DoctorRegistrationDto dto,
                                 BindingResult result, RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.doctor", result);
            redirectAttributes.addFlashAttribute("doctor", dto);
            return "redirect:/auth/register";
        }
        if (doctorRepository.existsByEmail(dto.getEmail())) {
            result.rejectValue("email", "error.doctor", "Email already registered");
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.doctor", result);
            redirectAttributes.addFlashAttribute("doctor", dto);
            redirectAttributes.addFlashAttribute("message", "Email already registered!");
            redirectAttributes.addFlashAttribute("messageType", "error");
            return "redirect:/auth/register";
        }
        if (doctorRepository.existsByLicenseNumber(dto.getLicenseNumber())) {
            result.rejectValue("licenseNumber", "error.doctor", "License number already registered");
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.doctor", result);
            redirectAttributes.addFlashAttribute("doctor", dto);
            redirectAttributes.addFlashAttribute("message", "License number already registered!");
            redirectAttributes.addFlashAttribute("messageType", "error");
            return "redirect:/auth/register";
        }
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "error.doctor", "Passwords do not match");
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.doctor", result);
            redirectAttributes.addFlashAttribute("doctor", dto);
            redirectAttributes.addFlashAttribute("message", "Passwords do not match!");
            redirectAttributes.addFlashAttribute("messageType", "error");
            return "redirect:/auth/register";
        }
        try {
            doctorService.registerDoctor(dto);
            redirectAttributes.addAttribute("message", "Registered successfully! We'll approve you within 24 hours.");
            redirectAttributes.addAttribute("messageType", "success");
            return "redirect:/auth/login";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Registration failed: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
            redirectAttributes.addFlashAttribute("doctor", dto);
            return "redirect:/auth/register";
        }
    }

    // RECEPTIONIST REGISTRATION
    @GetMapping("/receptionist/register")
    public String receptionistRegisterForm(Model model) {
        if (!model.containsAttribute("receptionist")) {
            model.addAttribute("receptionist", new ReceptionistRegistrationDto());
        }
        return "receptionist/register";
    }

    @PostMapping("/receptionist/register")
    public String registerReceptionist(@ModelAttribute("receptionist") @Valid ReceptionistRegistrationDto dto,
                                       BindingResult result, RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.receptionist", result);
            redirectAttributes.addFlashAttribute("receptionist", dto);
            return "redirect:/auth/receptionist/register";
        }
        if (receptionistRepository.existsByEmail(dto.getEmail())) {
            result.rejectValue("email", "error.receptionist", "Email already registered");
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.receptionist", result);
            redirectAttributes.addFlashAttribute("receptionist", dto);
            redirectAttributes.addFlashAttribute("message", "Email already registered!");
            redirectAttributes.addFlashAttribute("messageType", "error");
            return "redirect:/auth/receptionist/register";
        }
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "error.receptionist", "Passwords do not match");
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.receptionist", result);
            redirectAttributes.addFlashAttribute("receptionist", dto);
            redirectAttributes.addFlashAttribute("message", "Passwords do not match!");
            redirectAttributes.addFlashAttribute("messageType", "error");
            return "redirect:/auth/receptionist/register";
        }
        try {
            receptionistService.registerReceptionist(dto);
            redirectAttributes.addAttribute("message", "Receptionist registered successfully! Awaiting admin approval.");
            redirectAttributes.addAttribute("messageType", "success");
            return "redirect:/auth/login";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Registration failed: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
            redirectAttributes.addFlashAttribute("receptionist", dto);
            return "redirect:/auth/receptionist/register";
        }
    }

    // LAB TECHNICIAN REGISTRATION
    @GetMapping("/lab-tech/register")
    public String labTechRegisterForm(Model model) {
        if (!model.containsAttribute("labTechnician")) {
            model.addAttribute("labTechnician", new LabTechnicianRegistrationDto());
        }
        return "lab-technician/register";
    }

    @PostMapping("/lab-tech/register")
    public String registerLabTech(@ModelAttribute("labTechnician") @Valid LabTechnicianRegistrationDto dto,
                                  BindingResult result, RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.labTechnician", result);
            redirectAttributes.addFlashAttribute("labTechnician", dto);
            return "redirect:/auth/lab-tech/register";
        }
        if (labTechnicianRepository.existsByEmail(dto.getEmail())) {
            result.rejectValue("email", "error.labTechnician", "Email already registered");
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.labTechnician", result);
            redirectAttributes.addFlashAttribute("labTechnician", dto);
            redirectAttributes.addFlashAttribute("errorMessage", "Email already registered!");
            return "redirect:/auth/lab-tech/register";
        }
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "error.labTechnician", "Passwords do not match");
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.labTechnician", result);
            redirectAttributes.addFlashAttribute("labTechnician", dto);
            redirectAttributes.addFlashAttribute("errorMessage", "Passwords do not match!");
            return "redirect:/auth/lab-tech/register";
        }
        try {
            labTechnicianService.register(dto);
            redirectAttributes.addAttribute("message", "Registered successfully! Awaiting admin approval.");
            redirectAttributes.addAttribute("messageType", "success");
            return "redirect:/auth/login";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Registration failed: " + e.getMessage());
            redirectAttributes.addFlashAttribute("labTechnician", dto);
            return "redirect:/auth/lab-tech/register";
        }
    }

    // FORGOT PASSWORD (Unified)
    @GetMapping("/forgot-password")
    public String showForgotPasswordPage() {
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String processForgotPassword(@RequestParam("email") String email, RedirectAttributes redirectAttributes) {
        Optional<Doctor> doctorOpt = doctorRepository.findByEmail(email);
        if (doctorOpt.isPresent()) {
            doctorService.sendPasswordResetEmail(email);
            redirectAttributes.addFlashAttribute("message", "Password reset instructions sent to your email.");
            redirectAttributes.addFlashAttribute("messageType", "success");
            return "redirect:/auth/forgot-password";
        }
        Optional<Patient> patientOpt = patientRepository.findByEmail(email);
        if (patientOpt.isPresent()) {
            Patient patient = patientOpt.get();
            String tempPassword = UUID.randomUUID().toString().substring(0, 8);
            patient.setPassword(passwordEncoder.encode(tempPassword));
            patientRepository.save(patient);
            System.out.println("Temporary password for patient " + email + ": " + tempPassword);
            redirectAttributes.addFlashAttribute("message", "Temporary password sent to your email (check console in this demo).");
            redirectAttributes.addFlashAttribute("messageType", "success");
            return "redirect:/auth/forgot-password";
        }
        Optional<Receptionist> receptionistOpt = receptionistRepository.findByEmail(email);
        if (receptionistOpt.isPresent()) {
            Receptionist receptionist = receptionistOpt.get();
            String tempPassword = UUID.randomUUID().toString().substring(0, 8);
            receptionist.setPassword(passwordEncoder.encode(tempPassword));
            receptionistRepository.save(receptionist);
            System.out.println("Temporary password for receptionist " + email + ": " + tempPassword);
            redirectAttributes.addFlashAttribute("message", "Temporary password sent to your email (check console in this demo).");
            redirectAttributes.addFlashAttribute("messageType", "success");
            return "redirect:/auth/forgot-password";
        }
        redirectAttributes.addFlashAttribute("message", "No account found with this email!");
        redirectAttributes.addFlashAttribute("messageType", "error");
        return "redirect:/auth/forgot-password";
    }
}
