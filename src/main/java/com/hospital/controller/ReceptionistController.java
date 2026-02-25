package com.hospital.controller;

import com.hospital.dto.AppointmentFormDto;
import com.hospital.model.Appointment;
import com.hospital.model.Availability;
import com.hospital.model.Doctor;
import com.hospital.model.Patient;
import com.hospital.model.Receptionist;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.AvailabilityRepository;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.PatientRepository;
import com.hospital.repository.ReceptionistRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/receptionist")
public class ReceptionistController {

    private final ReceptionistRepository receptionistRepository;
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AvailabilityRepository availabilityRepository;

    @Autowired
    public ReceptionistController(ReceptionistRepository receptionistRepository,
                                  AppointmentRepository appointmentRepository,
                                  PatientRepository patientRepository,
                                  DoctorRepository doctorRepository,
                                  AvailabilityRepository availabilityRepository) {
        this.receptionistRepository = receptionistRepository;
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.availabilityRepository = availabilityRepository;
    }

    // ---------------- Dashboard ----------------
    @GetMapping("/dashboard")
    public String showDashboard(Model model) {
        LocalDate today = LocalDate.now();
        model.addAttribute("today", today.toString());

        List<Appointment> allAppointments = appointmentRepository.findAll();
        List<Appointment> todayAppointments = allAppointments.stream()
                .filter(appointment -> today.equals(appointment.getAppointmentDate()))
                .collect(Collectors.toList());

        model.addAttribute("countToday", todayAppointments.size());
        model.addAttribute("patientCount", patientRepository.count());
        model.addAttribute("doctorCount", doctorRepository.count());
        model.addAttribute("todayAppointments", todayAppointments);
        return "receptionist/dashboard";
    }

    // ---------------- Appointment List ----------------
    @GetMapping("/appointments")
    public String listAppointments(Model model) {
        model.addAttribute("appointments", appointmentRepository.findAll());
        return "receptionist/appointments-list";
    }

    @PostMapping("/appointments/{id}/approve")
    public String approveAppointment(@PathVariable Long id,
                                     RedirectAttributes redirectAttributes) {
        try {
            Appointment appointment = appointmentRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Invalid appointment ID"));

            appointment.setStatus(Appointment.AppointmentStatus.SCHEDULED);
            appointmentRepository.save(appointment);

            redirectAttributes.addFlashAttribute("message", "Appointment approved successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error approving appointment: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/receptionist/appointments";
    }

    @PostMapping("/appointments/{id}/cancel")
    public String cancelAppointment(@PathVariable Long id,
                                    @RequestParam(value = "reason", required = false) String reason,
                                    RedirectAttributes redirectAttributes) {
        try {
            Appointment appointment = appointmentRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Invalid appointment ID"));
            appointment.setStatus(Appointment.AppointmentStatus.CANCELLED);
            String note = (reason == null || reason.isBlank()) ? "Cancelled" : "Cancelled: " + reason.trim();
            appointment.setNotes(note);
            appointmentRepository.save(appointment);

            redirectAttributes.addFlashAttribute("message", "Appointment cancelled!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error cancelling appointment: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/receptionist/appointments";
    }

    // ---------------- Receptionist List ----------------
    @GetMapping("/list")
    public String listReceptionists(Model model) {
        model.addAttribute("receptionists", receptionistRepository.findAll());
        model.addAttribute("pendingReceptionists", receptionistRepository.findByApprovedFalse());
        return "receptionist/list";
    }

    @PostMapping("/{id}/toggle")
    public String toggleActive(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Receptionist receptionist = receptionistRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Receptionist not found"));

            receptionist.setActive(!receptionist.getActive());
            receptionistRepository.save(receptionist);

            redirectAttributes.addFlashAttribute("message", "Receptionist status updated!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error updating receptionist: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/receptionist/list";
    }

    @PostMapping("/{id}/approve")
    public String approveReceptionist(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Receptionist receptionist = receptionistRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Receptionist not found"));

            receptionist.setApproved(true);
            receptionistRepository.save(receptionist);

            redirectAttributes.addFlashAttribute("message", "Receptionist approved successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error approving receptionist: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/receptionist/list";
    }

    // ---------------- New Appointment ----------------
    @GetMapping("/newappointment")
    public String showNewAppointmentForm(Model model) {
        model.addAttribute("appointmentForm", new AppointmentFormDto());
        model.addAttribute("doctors", doctorRepository.findByApproved(true));

        // Get today's appointments for sidebar
        LocalDate today = LocalDate.now();
        List<Appointment> todayAppointments = appointmentRepository.findByAppointmentDate(today);
        model.addAttribute("todayAppointments", todayAppointments);

        // Get available slots (all future slots)
        List<Availability> availableSlots = availabilityRepository.findByDateGreaterThanEqual(LocalDate.now());
        model.addAttribute("availableSlots", availableSlots);

        // Debug
        System.out.println("Found " + availableSlots.size() + " slots");

        return "receptionist/new-appointment";
    }

    @PostMapping("/newappointment")
    public String createAppointment(@Valid @ModelAttribute AppointmentFormDto appointmentForm,
                                    BindingResult result,
                                    RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("message", "Please correct the errors in the form");
            redirectAttributes.addFlashAttribute("messageType", "error");
            return "redirect:/receptionist/newappointment";
        }

        try {
            // Find or create patient
            Patient patient = patientRepository.findByEmail(
                            appointmentForm.getPatientName().toLowerCase() + "@example.com")
                    .orElseGet(() -> {
                        Patient newPatient = new Patient();
                        newPatient.setFullName(appointmentForm.getPatientName());
                        newPatient.setEmail(appointmentForm.getPatientName().toLowerCase() + "@example.com");
                        newPatient.setPassword("temp123"); // Temporary password
                        return patientRepository.save(newPatient);
                    });

            // Find doctor
            Doctor doctor = doctorRepository.findById(appointmentForm.getDoctorId())
                    .orElseThrow(() -> new IllegalArgumentException("Invalid doctor ID"));

            // Create appointment
            Appointment appointment = new Appointment();
            appointment.setPatient(patient);
            appointment.setDoctor(doctor);
            appointment.setAppointmentDate(LocalDate.parse(appointmentForm.getDate()));
            appointment.setAppointmentTime(LocalTime.parse(appointmentForm.getTime()));
            appointment.setStatus(Appointment.AppointmentStatus.SCHEDULED);

            appointmentRepository.save(appointment);

            redirectAttributes.addFlashAttribute("message", "Appointment scheduled successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error creating appointment: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }

        return "redirect:/receptionist/appointments";
    }
}
