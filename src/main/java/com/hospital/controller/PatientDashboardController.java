package com.hospital.controller;

import com.hospital.model.*;
import com.hospital.repository.*;
import com.hospital.service.PatientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/patient")
public class PatientDashboardController {

    private final PatientService patientService;
    private final PasswordEncoder passwordEncoder;
    private final DoctorRepository doctorRepository;
    private final AvailabilityRepository availabilityRepository;
    private final AppointmentRepository appointmentRepository;
    private final LabTestRepository labTestRepository;

    @Autowired
    public PatientDashboardController(PatientService patientService,
                                      PasswordEncoder passwordEncoder,
                                      DoctorRepository doctorRepository,
                                      AvailabilityRepository availabilityRepository,
                                      AppointmentRepository appointmentRepository,
                                      LabTestRepository labTestRepository) {
        this.patientService = patientService;
        this.passwordEncoder = passwordEncoder;
        this.doctorRepository = doctorRepository;
        this.availabilityRepository = availabilityRepository;
        this.appointmentRepository = appointmentRepository;
        this.labTestRepository = labTestRepository;
    }

    // -------------------- Dashboard --------------------
    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        String email = authentication.getName();
        Patient patient = patientService.getPatientByEmail(email).orElseThrow();

        List<Appointment> appointments = appointmentRepository.findByPatientId(patient.getId());
        model.addAttribute("patient", patient);
        model.addAttribute("appointments", appointments);
        return "patient/patient-dashboard";
    }

    // -------------------- Profile --------------------
    @GetMapping("/profile")
    public String profile(Authentication authentication, Model model,
                          @ModelAttribute("successMessage") String successMessage,
                          @ModelAttribute("errorMessage") String errorMessage) {
        String email = authentication.getName();
        Patient patient = patientService.getPatientByEmail(email).orElseThrow();
        model.addAttribute("patient", patient);
        model.addAttribute("successMessage", successMessage);
        model.addAttribute("errorMessage", errorMessage);
        return "patient/patient-profile";
    }

    @PostMapping("/profile")
    public String updateProfile(Authentication authentication,
                                @ModelAttribute("patient") Patient updated,
                                RedirectAttributes redirectAttributes) {
        try {
            String email = authentication.getName();
            Patient existing = patientService.getPatientByEmail(email).orElseThrow();
            boolean changed = false;

            if (!existing.getFullName().equals(updated.getFullName())) {
                existing.setFullName(updated.getFullName());
                changed = true;
            }
            if (updated.getPhone() != null && !updated.getPhone().equals(existing.getPhone())) {
                existing.setPhone(updated.getPhone());
                changed = true;
            }
            if (updated.getGender() != null && !updated.getGender().equals(existing.getGender())) {
                existing.setGender(updated.getGender());
                changed = true;
            }
            if (updated.getAddress() != null && !updated.getAddress().equals(existing.getAddress())) {
                existing.setAddress(updated.getAddress());
                changed = true;
            }
            if (updated.getDateOfBirth() != null && !updated.getDateOfBirth().equals(existing.getDateOfBirth())) {
                existing.setDateOfBirth(updated.getDateOfBirth());
                changed = true;
            }

            if (changed) {
                patientService.savePatient(existing);
                redirectAttributes.addFlashAttribute("successMessage", "Profile updated successfully!");
            }

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to update profile. Please try again.");
        }
        return "redirect:/patient/profile";
    }

    // -------------------- Delete Account --------------------
    @PostMapping("/delete")
    public String deleteAccount(Authentication authentication, RedirectAttributes redirectAttributes) {
        try {
            String email = authentication.getName();
            Patient patient = patientService.getPatientByEmail(email)
                    .orElseThrow(() -> new IllegalStateException("Patient not found"));
            patientService.deletePatient(patient);
            SecurityContextHolder.clearContext(); // log out the user
            redirectAttributes.addFlashAttribute("successMessage", "Account deleted successfully.");
            return "redirect:/auth/login?deleted"; // redirect to your actual login page
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to delete account. Try again.");
            return "redirect:/auth/login";
        }
    }

    // -------------------- Change Password --------------------
    @GetMapping("/change-password")
    public String changePasswordPage(Model model,
                                     @ModelAttribute("successMessage") String successMessage,
                                     @ModelAttribute("errorMessage") String errorMessage) {
        model.addAttribute("successMessage", successMessage);
        model.addAttribute("errorMessage", errorMessage);
        return "patient/reset-password";
    }

    @PostMapping("/change-password")
    public String changePassword(Authentication authentication,
                                 @RequestParam("oldPassword") String oldPassword,
                                 @RequestParam("newPassword") String newPassword,
                                 @RequestParam("confirmPassword") String confirmPassword,
                                 RedirectAttributes redirectAttributes) {
        try {
            String email = authentication.getName();
            Patient patient = patientService.getPatientByEmail(email).orElseThrow();

            if (!passwordEncoder.matches(oldPassword, patient.getPassword())) {
                redirectAttributes.addFlashAttribute("errorMessage", "Old password is incorrect.");
                return "redirect:/patient/change-password";
            }

            if (!newPassword.equals(confirmPassword)) {
                redirectAttributes.addFlashAttribute("errorMessage", "New passwords do not match.");
                return "redirect:/patient/change-password";
            }

            patientService.updatePassword(patient, newPassword);
            redirectAttributes.addFlashAttribute("successMessage", "Password changed successfully.");
            return "redirect:/patient/profile";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to change password. Try again.");
            return "redirect:/patient/change-password";
        }
    }

    // -------------------- Book Appointment --------------------
    @GetMapping("/appointments")
    public String showAppointments(Authentication authentication, Model model,
                                   @ModelAttribute("successMessage") String successMessage,
                                   @ModelAttribute("errorMessage") String errorMessage) {
        String email = authentication.getName();
        Patient patient = patientService.getPatientByEmail(email).orElseThrow();

        List<Doctor> doctors = doctorRepository.findAll();

        List<Availability> availableSlots = availabilityRepository.findAll().stream()
                .filter(a -> !a.getDate().isBefore(LocalDate.now()))
                .collect(Collectors.toList());

        List<Appointment> appointments = appointmentRepository.findByPatientId(patient.getId());

        model.addAttribute("successMessage", successMessage);
        model.addAttribute("errorMessage", errorMessage);
        model.addAttribute("doctors", doctors);
        model.addAttribute("availableSlots", availableSlots);
        model.addAttribute("appointments", appointments);
        model.addAttribute("today", LocalDate.now());

        return "patient/book-appointment";
    }

    @PostMapping("/appointments/book")
    public String bookAppointment(Authentication authentication,
                                  @RequestParam("availabilityId") Long availabilityId,
                                  @RequestParam("reason") String reason,
                                  RedirectAttributes redirectAttributes) {
        try {
            String email = authentication.getName();
            Patient patient = patientService.getPatientByEmail(email).orElseThrow();

            Availability availability = availabilityRepository.findById(availabilityId)
                    .orElseThrow(() -> new IllegalArgumentException("Availability not found"));

            Appointment appointment = new Appointment(
                    availability.getDoctor(),
                    patient,
                    availability,
                    reason
            );
            appointmentRepository.save(appointment);
            redirectAttributes.addFlashAttribute("successMessage", "Appointment booked successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to book appointment: " + e.getMessage());
        }
        return "redirect:/patient/appointments";
    }

    // -------------------- Edit Appointment --------------------
    @PostMapping("/appointments/edit/{id}")
    public String editAppointment(@PathVariable Long id,
                                  @RequestParam("reason") String reason,
                                  Authentication authentication,
                                  RedirectAttributes redirectAttributes) {
        try {
            String email = authentication.getName();
            Patient patient = patientService.getPatientByEmail(email).orElseThrow();

            Appointment appointment = appointmentRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Appointment not found"));

            if (!appointment.getPatient().getId().equals(patient.getId())) {
                redirectAttributes.addFlashAttribute("errorMessage", "Unauthorized edit attempt.");
                return "redirect:/patient/appointments";
            }

            appointment.setReason(reason);
            appointmentRepository.save(appointment);
            redirectAttributes.addFlashAttribute("successMessage", "Appointment updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to update appointment: " + e.getMessage());
        }
        return "redirect:/patient/appointments";
    }

    // -------------------- Delete Appointment --------------------
    @PostMapping("/appointments/delete/{id}")
    public String deleteAppointment(@PathVariable Long id,
                                    Authentication authentication,
                                    RedirectAttributes redirectAttributes) {
        try {
            String email = authentication.getName();
            Patient patient = patientService.getPatientByEmail(email).orElseThrow();

            Appointment appointment = appointmentRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Appointment not found"));

            if (!appointment.getPatient().getId().equals(patient.getId())) {
                redirectAttributes.addFlashAttribute("errorMessage", "Unauthorized delete attempt.");
                return "redirect:/patient/appointments";
            }

            appointmentRepository.delete(appointment);
            redirectAttributes.addFlashAttribute("successMessage", "Appointment deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to delete appointment: " + e.getMessage());
        }
        return "redirect:/patient/appointments";
    }

    // -------------------- LAB REPORTS --------------------
    @GetMapping("/lab-reports")
    public String viewLabReports(Authentication authentication, Model model) {
        String email = authentication.getName();
        Patient patient = patientService.getPatientByEmail(email).orElseThrow();

        // Get lab tests for this patient through appointments
        List<LabTest> labTests = labTestRepository.findByAppointment_Patient_IdOrderByRequestedAtDesc(patient.getId());

        model.addAttribute("patient", patient);
        model.addAttribute("labTests", labTests);
        return "patient/patientLabReport";
    }
}
