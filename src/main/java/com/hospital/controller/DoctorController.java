package com.hospital.controller;

import com.hospital.model.*;
import com.hospital.repository.*;
import com.hospital.service.DoctorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/doctor")
public class DoctorController {

    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final LabTestRepository labTestRepository;
    private final AvailabilityRepository availabilityRepository;
    private final DoctorService doctorService;

    @Autowired
    public DoctorController(DoctorRepository doctorRepository,
                            AppointmentRepository appointmentRepository,
                            LabTestRepository labTestRepository,
                            AvailabilityRepository availabilityRepository,
                            DoctorService doctorService) {
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.labTestRepository = labTestRepository;
        this.availabilityRepository = availabilityRepository;
        this.doctorService = doctorService;
    }

    @ModelAttribute
    public void addAttributes(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();
        Doctor doctor = doctorRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Doctor not found"));
        model.addAttribute("currentDoctor", doctor);
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        Doctor doctor = (Doctor) model.getAttribute("currentDoctor");
        List<Appointment> appointments = appointmentRepository.findByDoctorId(doctor.getId());
        model.addAttribute("appointments", appointments);
        return "doctor/dashboard";
    }

    @GetMapping("/profile")
    public String profileForm(Model model) {
        model.addAttribute("doctor", model.getAttribute("currentDoctor"));
        return "doctor/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@ModelAttribute Doctor updatedDoctor) {
        Doctor current = (Doctor) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        doctorService.updateDoctorProfile(current.getId(), updatedDoctor);
        return "redirect:/doctor/dashboard?updated";
    }

    /** ---------------- AVAILABILITY ---------------- */
    @GetMapping("/availability")
    public String availabilityForm(Model model,
                                   @RequestParam(required = false) String message,
                                   @RequestParam(required = false) String messageType) {
        Doctor doctor = (Doctor) model.getAttribute("currentDoctor");
        model.addAttribute("availabilities", availabilityRepository.findByDoctorId(doctor.getId()));
        model.addAttribute("availability", new Availability());
        model.addAttribute("message", message);
        model.addAttribute("messageType", messageType);
        return "doctor/availability";
    }

    @PostMapping("/availability")
    public String setAvailability(@ModelAttribute Availability availability,
                                  RedirectAttributes redirectAttrs) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Doctor doctor = doctorRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new RuntimeException("Doctor not found"));

        // Validate end time after start time
        if (availability.getEndTime().isBefore(availability.getStartTime()) ||
                availability.getEndTime().equals(availability.getStartTime())) {
            redirectAttrs.addAttribute("message", "End time must be after start time!");
            redirectAttrs.addAttribute("messageType", "error");
            return "redirect:/doctor/availability";
        }

        availability.setDoctor(doctor);
        availabilityRepository.save(availability);

        redirectAttrs.addAttribute("message", "Availability added successfully!");
        redirectAttrs.addAttribute("messageType", "success");
        return "redirect:/doctor/availability";
    }

    @DeleteMapping("/availability/delete/{id}")
    @ResponseBody
    public ResponseEntity<Void> deleteAvailability(@PathVariable Long id) {
        availabilityRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/availability/edit/{id}")
    public String editAvailability(@PathVariable Long id, Model model) {
        Availability availability = availabilityRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Availability not found"));

        Doctor doctor = (Doctor) model.getAttribute("currentDoctor");
        model.addAttribute("availability", availability);
        model.addAttribute("availabilities", availabilityRepository.findByDoctorId(doctor.getId()));
        model.addAttribute("message", "Edit the slot and save changes.");
        model.addAttribute("messageType", "success");
        return "doctor/availability";
    }

    @PostMapping("/availability/update")
    public String updateAvailability(@ModelAttribute Availability availability,
                                     RedirectAttributes redirectAttrs) {
        // Validate end time after start time
        if (availability.getEndTime().isBefore(availability.getStartTime()) ||
                availability.getEndTime().equals(availability.getStartTime())) {
            redirectAttrs.addAttribute("message", "End time must be after start time!");
            redirectAttrs.addAttribute("messageType", "error");
            return "redirect:/doctor/availability";
        }

        availabilityRepository.save(availability);
        redirectAttrs.addAttribute("message", "Availability updated successfully!");
        redirectAttrs.addAttribute("messageType", "success");
        return "redirect:/doctor/availability";
    }

    /** ---------------- APPOINTMENTS ---------------- */
    @GetMapping("/appointments")
    public String viewAppointments(Model model) {
        Doctor doctor = (Doctor) model.getAttribute("currentDoctor");
        List<Appointment> appointments = appointmentRepository.findByDoctorId(doctor.getId());
        model.addAttribute("appointments", appointments);
        return "doctor/appointments";
    }

    /** ---------------- LAB REPORT REQUEST ---------------- */
    @GetMapping("/lab-request")
    public String labRequestPage(Model model) {
        Doctor doctor = (Doctor) model.getAttribute("currentDoctor");
        List<Appointment> appointments = appointmentRepository.findByDoctorId(doctor.getId());
        model.addAttribute("appointments", appointments);
        model.addAttribute("labTest", new LabTest());
        return "doctor/lab-request";
    }

    @PostMapping("/lab-request")
    public String requestLabReport(@ModelAttribute LabTest labTest,
                                   @RequestParam Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found"));

        labTest.setAppointment(appointment);
        labTest.setStatus("REQUESTED");
        labTestRepository.save(labTest);

        return "redirect:/doctor/lab-request?success";
    }
}
