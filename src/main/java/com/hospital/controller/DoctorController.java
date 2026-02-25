package com.hospital.controller;

import com.hospital.model.*;
import com.hospital.repository.*;
import com.hospital.service.DoctorService;
import com.hospital.service.LabTestService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/doctor")
public class DoctorController {
    private static final Logger logger = LoggerFactory.getLogger(DoctorController.class);

    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final LabTestRepository labTestRepository;
    private final AvailabilityRepository availabilityRepository;
    private final DoctorService doctorService;
    private final LabTestService labTestService;

    @Autowired
    public DoctorController(DoctorRepository doctorRepository,
                            AppointmentRepository appointmentRepository,
                            LabTestRepository labTestRepository,
                            AvailabilityRepository availabilityRepository,
                            DoctorService doctorService,
                            LabTestService labTestService) {
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.labTestRepository = labTestRepository;
        this.availabilityRepository = availabilityRepository;
        this.doctorService = doctorService;
        this.labTestService = labTestService;
    }

    /** ---------------- COMMON ATTRIBUTE ---------------- */
    @ModelAttribute
    public void addAttributes(Model model) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
                String email = auth.getName();
                Doctor doctor = doctorRepository.findByEmail(email)
                        .orElseThrow(() -> new RuntimeException("Doctor not found"));
                model.addAttribute("currentDoctor", doctor);
            }
        } catch (Exception e) {
            logger.warn("Error adding currentDoctor attribute: ", e);
        }
    }

    /** ---------------- DASHBOARD ---------------- */
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        try {
            Doctor doctor = (Doctor) model.getAttribute("currentDoctor");
            if (doctor == null) {
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                String email = auth.getName();
                doctor = doctorRepository.findByEmail(email)
                        .orElseThrow(() -> new RuntimeException("Doctor not found"));
                model.addAttribute("currentDoctor", doctor);
            }
            List<Appointment> appointments = appointmentRepository.findByDoctorId(doctor.getId());
            logger.info("Found {} appointments for doctor ID: {}", appointments.size(), doctor.getId());
            model.addAttribute("appointments", appointments);
            return "doctor/dashboard";
        } catch (Exception e) {
            logger.error("Error loading dashboard: ", e);
            model.addAttribute("appointments", List.of());
            return "doctor/dashboard";
        }
    }

    /** ---------------- PROFILE ---------------- */
    @GetMapping("/profile")
    public String profileForm(Model model) {
        Doctor doctor = (Doctor) model.getAttribute("currentDoctor");
        model.addAttribute("doctor", doctor);
        return "doctor/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@ModelAttribute Doctor updatedDoctor,
                                RedirectAttributes redirectAttributes,
                                @ModelAttribute("currentDoctor") Doctor currentDoctor) {
        try {
            doctorService.updateDoctorProfile(currentDoctor.getId(), updatedDoctor);
            redirectAttributes.addFlashAttribute("message", "Profile updated successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error updating profile: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/doctor/profile";
    }

    /** ---------------- CHANGE PASSWORD ---------------- */
    @GetMapping("/change-password")
    public String changePasswordForm(Model model) {
        return "doctor/change-password";
    }

    @PostMapping("/change-password")
    public String changePassword(@RequestParam String currentPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 RedirectAttributes redirectAttrs,
                                 @ModelAttribute("currentDoctor") Doctor currentDoctor) {
        if (!newPassword.equals(confirmPassword)) {
            redirectAttrs.addFlashAttribute("message", "New password and confirmation do not match!");
            redirectAttrs.addFlashAttribute("messageType", "error");
            return "redirect:/doctor/change-password";
        }
        boolean changed = doctorService.changePassword(currentDoctor.getId(), currentPassword, newPassword);
        if (changed) {
            redirectAttrs.addFlashAttribute("message", "Password changed successfully!");
            redirectAttrs.addFlashAttribute("messageType", "success");
        } else {
            redirectAttrs.addFlashAttribute("message", "Current password is incorrect!");
            redirectAttrs.addFlashAttribute("messageType", "error");
        }
        return "redirect:/doctor/change-password";
    }

    /** ---------------- AVAILABILITY ---------------- */
    @GetMapping("/availability")
    public String availabilityForm(Model model) {
        Doctor doctor = (Doctor) model.getAttribute("currentDoctor");
        model.addAttribute("availabilities", availabilityRepository.findByDoctorId(doctor.getId()));
        model.addAttribute("availability", new Availability());
        return "doctor/availability";
    }

    @PostMapping("/availability/update")
    public String updateAvailability(@ModelAttribute Availability availability, RedirectAttributes redirectAttrs) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
                redirectAttrs.addFlashAttribute("message", "Authentication required!");
                redirectAttrs.addFlashAttribute("messageType", "error");
                return "redirect:/doctor/availability";
            }

            String email = auth.getName();
            Doctor currentDoctor = doctorRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("Doctor not found"));

            if (availability.getEndTime().isBefore(availability.getStartTime()) ||
                    availability.getEndTime().equals(availability.getStartTime())) {
                redirectAttrs.addFlashAttribute("message", "End time must be after start time!");
                redirectAttrs.addFlashAttribute("messageType", "error");
                return "redirect:/doctor/availability";
            }

            if (availability.getId() != null) {
                Availability existing = availabilityRepository.findById(availability.getId())
                        .orElseThrow(() -> new IllegalArgumentException("Availability not found"));
                if (!existing.getDoctor().getId().equals(currentDoctor.getId())) {
                    redirectAttrs.addFlashAttribute("message", "You are not authorized to update this slot!");
                    redirectAttrs.addFlashAttribute("messageType", "error");
                    return "redirect:/doctor/availability";
                }
                existing.setDate(availability.getDate());
                existing.setStartTime(availability.getStartTime());
                existing.setEndTime(availability.getEndTime());
                availabilityRepository.save(existing);
            } else {
                availability.setDoctor(currentDoctor);
                availabilityRepository.save(availability);
            }

            redirectAttrs.addFlashAttribute("message", "Availability saved successfully!");
            redirectAttrs.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            logger.error("Error saving availability: ", e);
            redirectAttrs.addFlashAttribute("message", "Error: " + e.getMessage());
            redirectAttrs.addFlashAttribute("messageType", "error");
        }
        return "redirect:/doctor/availability";
    }

    @GetMapping("/availability/edit/{id}")
    public String editAvailability(@PathVariable Long id, Model model, RedirectAttributes redirectAttrs) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
                redirectAttrs.addFlashAttribute("message", "Authentication required!");
                redirectAttrs.addFlashAttribute("messageType", "error");
                return "redirect:/doctor/availability";
            }

            String email = auth.getName();
            Doctor currentDoctor = doctorRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("Doctor not found"));

            Availability availability = availabilityRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Availability not found"));

            if (!availability.getDoctor().getId().equals(currentDoctor.getId())) {
                redirectAttrs.addFlashAttribute("message", "You are not authorized to edit this slot!");
                redirectAttrs.addFlashAttribute("messageType", "error");
                return "redirect:/doctor/availability";
            }

            model.addAttribute("availability", availability);
            model.addAttribute("availabilities", availabilityRepository.findByDoctorId(currentDoctor.getId()));
            model.addAttribute("currentDoctor", currentDoctor);
            return "doctor/availability";

        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("message", "Error loading availability: " + e.getMessage());
            redirectAttrs.addFlashAttribute("messageType", "error");
            return "redirect:/doctor/availability";
        }
    }

    @PostMapping("/availability/delete/{id}")
    @ResponseBody
    public ResponseEntity<String> deleteAvailability(@PathVariable Long id) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
                return ResponseEntity.status(403).body("Authentication required!");
            }

            String email = auth.getName();
            Doctor currentDoctor = doctorRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("Doctor not found"));

            Availability availability = availabilityRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Availability not found"));

            if (!availability.getDoctor().getId().equals(currentDoctor.getId())) {
                return ResponseEntity.status(403).body("You are not authorized to delete this slot!");
            }

            availabilityRepository.delete(availability);
            return ResponseEntity.ok("Availability deleted successfully!");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error deleting availability: " + e.getMessage());
        }
    }

    /** ---------------- APPOINTMENTS ---------------- */
    @GetMapping("/appointments")
    public String viewAppointments(Model model) {
        try {
            Doctor doctor = (Doctor) model.getAttribute("currentDoctor");
            if (doctor == null) {
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
                    throw new RuntimeException("Authentication required");
                }
                String email = auth.getName();
                doctor = doctorRepository.findByEmail(email)
                        .orElseThrow(() -> new RuntimeException("Doctor not found"));
                model.addAttribute("currentDoctor", doctor);
            }

            List<Appointment> appointments = appointmentRepository.findByDoctorId(doctor.getId());
            model.addAttribute("appointments", appointments);
            model.addAttribute("today", LocalDate.now());
            return "doctor/appointments";
        } catch (Exception e) {
            logger.error("Error loading appointments: ", e);
            model.addAttribute("message", "Error loading appointments: " + e.getMessage());
            model.addAttribute("messageType", "error");
            model.addAttribute("appointments", List.of());
            model.addAttribute("today", LocalDate.now());
            return "doctor/appointments";
        }
    }

    @PostMapping("/appointments/update-status/{id}")
    public String updateAppointmentStatus(@PathVariable Long id,
                                          @RequestParam("status") Appointment.AppointmentStatus status,
                                          @RequestParam(value = "diagnosis", required = false) String diagnosis,
                                          @RequestParam(value = "notes", required = false) String notes,
                                          RedirectAttributes redirectAttributes,
                                          @ModelAttribute("currentDoctor") Doctor currentDoctor) {
        try {
            Appointment appointment = appointmentRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Appointment not found"));
            if (!appointment.getDoctor().getId().equals(currentDoctor.getId())) {
                redirectAttributes.addFlashAttribute("message", "You are not authorized to update this appointment!");
                redirectAttributes.addFlashAttribute("messageType", "error");
                return "redirect:/doctor/appointments";
            }
            appointment.setStatus(status);
            if (diagnosis != null) appointment.setDiagnosis(diagnosis);
            if (notes != null) appointment.setNotes(notes);
            appointmentRepository.save(appointment);
            redirectAttributes.addFlashAttribute("message", "Appointment status updated successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error updating appointment: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/doctor/appointments";
    }

    /** ---------------- LAB REPORT REQUEST ---------------- */
    @GetMapping("/lab-request")
    public String labRequestPage(Model model) {
        try {
            Doctor doctor = (Doctor) model.getAttribute("currentDoctor");
            if (doctor == null) {
                throw new RuntimeException("Doctor not found in model");
            }

            // Get appointments for doctor
            List<Appointment> appointments = appointmentRepository.findByDoctorId(doctor.getId());
            logger.info("Found {} appointments for doctor ID: {}", appointments.size(), doctor.getId());

            // Check for appointments with null availability
            for (Appointment appointment : appointments) {
                if (appointment.getAvailability() == null) {
                    logger.warn("Appointment ID {} has null availability", appointment.getId());
                }
            }

            model.addAttribute("appointments", appointments);

            // Get lab tests
            List<LabTest> labTests = labTestRepository.findByAppointment_Doctor_IdOrderByRequestedAtDesc(doctor.getId());
            model.addAttribute("labTests", labTests);

            model.addAttribute("labTest", new LabTest());
            return "doctor/lab-request";
        } catch (Exception e) {
            logger.error("Error loading lab request page: ", e);
            model.addAttribute("appointments", List.of());
            model.addAttribute("labTests", List.of());
            model.addAttribute("message", "Error loading lab requests: " + e.getMessage());
            model.addAttribute("messageType", "error");
            return "doctor/lab-request";
        }
    }

    @PostMapping("/lab-request")
    public String requestLabReport(@ModelAttribute LabTest labTest,
                                   @RequestParam Long appointmentId,
                                   RedirectAttributes redirectAttributes) {
        try {
            Appointment appointment = appointmentRepository.findById(appointmentId)
                    .orElseThrow(() -> new IllegalArgumentException("Appointment not found"));
            labTest.setAppointment(appointment);
            labTest.setStatus("REQUESTED");
            labTest.setRequestedAt(LocalDateTime.now());
            labTestRepository.save(labTest);
            redirectAttributes.addFlashAttribute("message", "Lab test requested successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error requesting lab test: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/doctor/lab-request";
    }

    /** ---------------- DOWNLOAD LAB REPORT ---------------- */
    @GetMapping("/lab-reports/{id}/download")
    public void downloadLabReport(@PathVariable Long id, HttpServletResponse response) throws IOException {
        try {
            Path path = labTestService.getReportPath(id);
            if (path == null || !path.toFile().exists()) {
                response.setStatus(404);
                return;
            }
            FileSystemResource fs = new FileSystemResource(path);
            response.setContentType("application/octet-stream");
            response.setHeader("Content-Disposition", "attachment; filename=\"" + fs.getFilename() + "\"");
            FileCopyUtils.copy(fs.getInputStream(), response.getOutputStream());
            response.flushBuffer();
        } catch (Exception e) {
            response.setStatus(404);
        }
    }
}
