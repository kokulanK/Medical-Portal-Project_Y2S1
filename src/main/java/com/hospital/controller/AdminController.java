package com.hospital.controller;

import com.hospital.model.*;
import com.hospital.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final DoctorRepository doctorRepo;
    private final ReceptionistRepository recRepo;
    private final LabTechnicianRepository labTechRepo;
    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminController(DoctorRepository doctorRepo,
                           ReceptionistRepository recRepo,
                           LabTechnicianRepository labTechRepo,
                           PatientRepository patientRepository,
                           AppointmentRepository appointmentRepository,
                           PasswordEncoder passwordEncoder) {
        this.doctorRepo = doctorRepo;
        this.recRepo = recRepo;
        this.labTechRepo = labTechRepo;
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /* ---------------- DASHBOARD PAGE ---------------- */
    @GetMapping("/dashboard")
    public String showDashboard(Model model) {
        long patientCount = patientRepository.count();
        long doctorCount = doctorRepo.countByApproved(true);

        LocalDate today = LocalDate.now();
        long countToday = appointmentRepository.countByAppointmentDate(today);

        long pendingApprovals = doctorRepo.countByApproved(false)
                + recRepo.countByApproved(false)
                + labTechRepo.countByApproved(false);

        List<Appointment> todayAppointments = appointmentRepository.findByAppointmentDate(today);

        model.addAttribute("patientCount", patientCount);
        model.addAttribute("doctorCount", doctorCount);
        model.addAttribute("countToday", countToday);
        model.addAttribute("pendingApprovals", pendingApprovals);
        model.addAttribute("todayAppointments", todayAppointments);

        return "admin/dashboard";
    }

    /* ---------------- MANAGE DOCTORS ---------------- */
    @GetMapping("/doctors")
    public String showDoctors(Model model,
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "10") int size,
                              @RequestParam(defaultValue = "") String search) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("fullName"));
        Page<Doctor> doctorsPage;

        if (!search.isEmpty()) {
            doctorsPage = doctorRepo.findByFullNameContainingIgnoreCaseOrSpecializationContainingIgnoreCaseOrEmailContainingIgnoreCase(
                    search, search, search, pageable);
        } else {
            doctorsPage = doctorRepo.findAll(pageable);
        }

        model.addAttribute("doctors", doctorsPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", doctorsPage.getTotalPages());
        model.addAttribute("totalItems", doctorsPage.getTotalElements());
        model.addAttribute("search", search);

        return "admin/doctors";
    }

    @PostMapping("/doctors/add")
    public String addDoctor(@RequestParam String fullName,
                            @RequestParam String email,
                            @RequestParam String specialization,
                            @RequestParam String licenseNumber,
                            @RequestParam String phone,
                            @RequestParam String password,
                            RedirectAttributes redirectAttributes) {

        try {
            if (doctorRepo.existsByEmail(email)) {
                redirectAttributes.addFlashAttribute("message", "Email already exists!");
                redirectAttributes.addFlashAttribute("messageType", "error");
                return "redirect:/admin/doctors";
            }
            if (doctorRepo.existsByLicenseNumber(licenseNumber)) {
                redirectAttributes.addFlashAttribute("message", "License number already exists!");
                redirectAttributes.addFlashAttribute("messageType", "error");
                return "redirect:/admin/doctors";
            }

            Doctor doctor = new Doctor();
            doctor.setFullName(fullName);
            doctor.setEmail(email);
            doctor.setSpecialization(specialization);
            doctor.setLicenseNumber(licenseNumber);
            doctor.setPhone(phone);
            doctor.setPassword(passwordEncoder.encode(password));
            doctor.setApproved(true); // auto-approve when added by admin

            doctorRepo.save(doctor);

            redirectAttributes.addFlashAttribute("message", "Doctor added successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error adding doctor: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }

        return "redirect:/admin/doctors";
    }

    @PostMapping("/doctors/{id}/approve")
    public String approveDoctor(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Doctor doctor = doctorRepo.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Doctor not found"));
            doctor.setApproved(true);
            doctorRepo.save(doctor);

            redirectAttributes.addFlashAttribute("message", "Doctor approved successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error approving doctor: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/admin/doctors";
    }

    @PostMapping("/doctors/{id}/delete")
    public String deleteDoctor(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            doctorRepo.deleteById(id);
            redirectAttributes.addFlashAttribute("message", "Doctor deleted successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error deleting doctor: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/admin/doctors";
    }

    /* ----- DOCTOR LEGACY EDIT PAGE (optional) ----- */
    @GetMapping("/doctors/edit/{id}")
    public String showEditDoctorForm(@PathVariable Long id, Model model) {
        try {
            Doctor doctor = doctorRepo.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Doctor not found"));
            model.addAttribute("doctor", doctor);
            return "admin/edit-doctor";
        } catch (Exception e) {
            return "redirect:/admin/doctors";
        }
    }

    @PostMapping("/doctors/update/{id}")
    public String updateDoctor(@PathVariable Long id,
                               @RequestParam String fullName,
                               @RequestParam String email,
                               @RequestParam String specialization,
                               @RequestParam String licenseNumber,
                               @RequestParam String phone,
                               RedirectAttributes redirectAttributes) {
        try {
            Doctor doctor = doctorRepo.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Doctor not found"));

            doctor.setFullName(fullName);
            doctor.setEmail(email);
            doctor.setSpecialization(specialization);
            doctor.setLicenseNumber(licenseNumber);
            doctor.setPhone(phone);

            doctorRepo.save(doctor);

            redirectAttributes.addFlashAttribute("message", "Doctor updated successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error updating doctor: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/admin/doctors";
    }

    /* ---------------- MANAGE PATIENTS ---------------- */
    @GetMapping("/patients")
    public String showPatients(Model model,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "10") int size,
                               @RequestParam(defaultValue = "") String search) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("fullName"));
        Page<Patient> patientsPage;

        if (!search.isEmpty()) {
            patientsPage = patientRepository
                    .findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrPatientIdContainingIgnoreCase(
                            search, search, search, pageable);
        } else {
            patientsPage = patientRepository.findAll(pageable);
        }

        model.addAttribute("patients", patientsPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", patientsPage.getTotalPages());
        model.addAttribute("totalItems", patientsPage.getTotalElements());
        model.addAttribute("search", search);

        return "admin/patients";
    }

    @PostMapping("/patients/add")
    public String addPatient(@RequestParam String fullName,
                             @RequestParam String email,
                             @RequestParam String phone,
                             @RequestParam String gender,
                             @RequestParam String dateOfBirth,
                             @RequestParam String password,
                             @RequestParam(required = false) String address,
                             RedirectAttributes redirectAttributes) {

        try {
            if (patientRepository.existsByEmail(email)) {
                redirectAttributes.addFlashAttribute("message", "Email already exists!");
                redirectAttributes.addFlashAttribute("messageType", "error");
                return "redirect:/admin/patients";
            }

            Patient patient = new Patient();
            patient.setFullName(fullName);
            patient.setEmail(email);
            patient.setPhone(phone);
            patient.setGender(gender == null ? null : gender.trim().toUpperCase());
            patient.setDateOfBirth(LocalDate.parse(dateOfBirth));
            patient.setPassword(passwordEncoder.encode(password));
            patient.setAddress(address);

            patientRepository.save(patient);

            redirectAttributes.addFlashAttribute("message", "Patient added successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error adding patient: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }

        return "redirect:/admin/patients";
    }

    @PostMapping("/patients/{id}/delete")
    public String deletePatient(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            patientRepository.deleteById(id);
            redirectAttributes.addFlashAttribute("message", "Patient deleted successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error deleting patient: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/admin/patients";
    }

    /* ----- PATIENT LEGACY EDIT PAGE (optional) ----- */
    @GetMapping("/patients/edit/{id}")
    public String showEditPatientForm(@PathVariable Long id, Model model) {
        try {
            Patient patient = patientRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Patient not found"));
            model.addAttribute("patient", patient);
            return "admin/edit-patient";
        } catch (Exception e) {
            return "redirect:/admin/patients";
        }
    }

    @PostMapping("/patients/update/{id}")
    public String updatePatient(@PathVariable Long id,
                                @RequestParam String fullName,
                                @RequestParam String email,
                                @RequestParam String phone,
                                @RequestParam String gender,
                                @RequestParam String dateOfBirth,
                                @RequestParam(required = false) String address,
                                RedirectAttributes redirectAttributes) {
        try {
            Patient patient = patientRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Patient not found"));

            patient.setFullName(fullName);
            patient.setEmail(email);
            patient.setPhone(phone);
            patient.setGender(gender == null ? null : gender.trim().toUpperCase());
            patient.setDateOfBirth(LocalDate.parse(dateOfBirth));
            patient.setAddress(address);

            patientRepository.save(patient);

            redirectAttributes.addFlashAttribute("message", "Patient updated successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error updating patient: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/admin/patients";
    }

    /* ---------------- MANAGE RECEPTIONISTS ---------------- */
    @GetMapping("/receptionists")
    public String showReceptionists(Model model,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "10") int size,
                                    @RequestParam(defaultValue = "") String search) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("fullName"));
        Page<Receptionist> receptionistsPage;

        if (!search.isEmpty()) {
            receptionistsPage = recRepo.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                    search, search, pageable);
        } else {
            receptionistsPage = recRepo.findAll(pageable);
        }

        model.addAttribute("receptionists", receptionistsPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", receptionistsPage.getTotalPages());
        model.addAttribute("totalItems", receptionistsPage.getTotalElements());
        model.addAttribute("search", search);

        return "admin/receptionists";
    }

    @PostMapping("/receptionists/add")
    public String addReceptionist(@RequestParam String fullName,
                                  @RequestParam String email,
                                  @RequestParam String phone,
                                  @RequestParam String password,
                                  @RequestParam(required = false) String address,
                                  @RequestParam(required = false) Boolean autoApprove,
                                  RedirectAttributes redirectAttributes) {

        try {
            if (recRepo.existsByEmail(email)) {
                redirectAttributes.addFlashAttribute("message", "Email already exists!");
                redirectAttributes.addFlashAttribute("messageType", "error");
                return "redirect:/admin/receptionists";
            }

            Receptionist receptionist = new Receptionist();
            receptionist.setFullName(fullName);
            receptionist.setEmail(email);
            receptionist.setPhone(phone);
            receptionist.setPassword(passwordEncoder.encode(password));
            receptionist.setAddress(address);
            receptionist.setApproved(autoApprove != null && autoApprove);
            receptionist.setActive(true);

            recRepo.save(receptionist);

            redirectAttributes.addFlashAttribute("message", "Receptionist added successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error adding receptionist: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }

        return "redirect:/admin/receptionists";
    }

    @PostMapping("/receptionists/{id}/approve")
    public String approveReceptionist(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Receptionist receptionist = recRepo.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Receptionist not found"));
            receptionist.setApproved(true);
            recRepo.save(receptionist);

            redirectAttributes.addFlashAttribute("message", "Receptionist approved successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error approving receptionist: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/admin/receptionists";
    }

    @PostMapping("/receptionists/{id}/toggle")
    public String toggleReceptionist(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Receptionist receptionist = recRepo.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Receptionist not found"));
            receptionist.setActive(!receptionist.getActive());
            recRepo.save(receptionist);

            String status = receptionist.getActive() ? "activated" : "deactivated";
            redirectAttributes.addFlashAttribute("message", "Receptionist " + status + " successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error updating receptionist: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/admin/receptionists";
    }

    @PostMapping("/receptionists/{id}/delete")
    public String deleteReceptionist(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            recRepo.deleteById(id);
            redirectAttributes.addFlashAttribute("message", "Receptionist deleted successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error deleting receptionist: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/admin/receptionists";
    }

    /* ----- RECEPTIONIST LEGACY EDIT PAGE (optional) ----- */
    @GetMapping("/receptionists/edit/{id}")
    public String showEditReceptionistForm(@PathVariable Long id, Model model) {
        try {
            Receptionist receptionist = recRepo.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Receptionist not found"));
            model.addAttribute("receptionist", receptionist);
            return "admin/edit-receptionist";
        } catch (Exception e) {
            return "redirect:/admin/receptionists";
        }
    }

    @PostMapping("/receptionists/update/{id}")
    public String updateReceptionist(@PathVariable Long id,
                                     @RequestParam String fullName,
                                     @RequestParam String email,
                                     @RequestParam String phone,
                                     @RequestParam(required = false) String address,
                                     RedirectAttributes redirectAttributes) {
        try {
            Receptionist receptionist = recRepo.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Receptionist not found"));

            receptionist.setFullName(fullName);
            receptionist.setEmail(email);
            receptionist.setPhone(phone);
            receptionist.setAddress(address);

            recRepo.save(receptionist);

            redirectAttributes.addFlashAttribute("message", "Receptionist updated successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error updating receptionist: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/admin/receptionists";
    }

    /* ---------------- APPOINTMENTS ---------------- */
    @GetMapping("/appointments")
    public String showAppointments(Model model,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "10") int size,
                                   @RequestParam(defaultValue = "") String search,
                                   @RequestParam(defaultValue = "") String status,
                                   @RequestParam(defaultValue = "") String date) {

        Pageable pageable = PageRequest.of(
                page, size,
                Sort.by("appointmentDate").descending().and(Sort.by("appointmentTime"))
        );
        Page<Appointment> appointmentsPage = appointmentRepository.findAll(pageable);

        long todayCount = appointmentRepository.countByAppointmentDate(LocalDate.now());
        long completedCount = appointmentRepository.countByStatus(Appointment.AppointmentStatus.COMPLETED);
        long pendingCount = appointmentRepository.countByStatus(Appointment.AppointmentStatus.SCHEDULED);
        long cancelledCount = appointmentRepository.countByStatus(Appointment.AppointmentStatus.CANCELLED);

        model.addAttribute("appointments", appointmentsPage.getContent());
        model.addAttribute("todayCount", todayCount);
        model.addAttribute("completedCount", completedCount);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("cancelledCount", cancelledCount);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", appointmentsPage.getTotalPages());
        model.addAttribute("totalItems", appointmentsPage.getTotalElements());
        model.addAttribute("search", search);
        model.addAttribute("status", status);
        model.addAttribute("date", date);

        return "admin/appointments";
    }

    @PostMapping("/appointments/{id}/delete")
    public String deleteAppointment(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            appointmentRepository.deleteById(id);
            redirectAttributes.addFlashAttribute("message", "Appointment deleted successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error deleting appointment: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/admin/appointments";
    }

    /* ---------------- REPORTS ---------------- */
    @GetMapping("/reports")
    public String showReports(Model model) {
        long totalPatients = patientRepository.count();
        long totalAppointments = appointmentRepository.count();
        long totalDoctors = doctorRepo.countByApproved(true);

        double revenue = 248750.0; // placeholder
        int avgWaitTime = 18;      // placeholder

        model.addAttribute("totalPatients", totalPatients);
        model.addAttribute("totalAppointments", totalAppointments);
        model.addAttribute("revenue", revenue);
        model.addAttribute("avgWaitTime", avgWaitTime);

        return "admin/reports";
    }

    /* ---------------- SETTINGS ---------------- */
    @GetMapping("/settings")
    public String showSettings() {
        return "admin/settings";
    }

    /* ---------------- PENDING APPROVALS ---------------- */
    @GetMapping("/approvals")
    public String showApprovals(Model model) {
        List<Map<String, Object>> pendingDoctors = doctorRepo.findByApprovedFalse().stream()
                .map(d -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", d.getId());
                    m.put("name", d.getFullName());
                    m.put("specialization", d.getSpecialization());
                    m.put("email", d.getEmail());
                    return m;
                }).collect(Collectors.toList());

        List<Map<String, Object>> pendingReceptionists = recRepo.findByApprovedFalse().stream()
                .map(r -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", r.getId());
                    m.put("name", r.getFullName());
                    m.put("phone", r.getPhone());
                    m.put("email", r.getEmail());
                    return m;
                }).collect(Collectors.toList());

        List<Map<String, Object>> pendingLabTechs = labTechRepo.findByApprovedFalse().stream()
                .map(l -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", l.getId());
                    m.put("name", l.getFullName());
                    m.put("department", "Laboratory");
                    m.put("email", l.getEmail());
                    return m;
                }).collect(Collectors.toList());

        model.addAttribute("pendingDoctors", pendingDoctors);
        model.addAttribute("pendingReceptionists", pendingReceptionists);
        model.addAttribute("pendingLabTechs", pendingLabTechs);

        return "admin/RegisterApprovalPage";
    }

    @PostMapping("/approve-doctor")
    public String approveDoctorFromApprovals(@RequestParam Long doctorId, RedirectAttributes ra) {
        Doctor d = doctorRepo.findById(doctorId).orElseThrow();
        d.setApproved(true);
        doctorRepo.save(d);
        ra.addFlashAttribute("message", "Doctor approved.");
        ra.addFlashAttribute("messageType", "success");
        return "redirect:/admin/approvals";
    }

    @PostMapping("/reject-doctor")
    public String rejectDoctorFromApprovals(@RequestParam Long doctorId, RedirectAttributes ra) {
        doctorRepo.deleteById(doctorId);
        ra.addFlashAttribute("message", "Doctor rejected & removed.");
        ra.addFlashAttribute("messageType", "success");
        return "redirect:/admin/approvals";
    }

    @PostMapping("/approve-receptionist")
    public String approveReceptionistFromApprovals(@RequestParam Long receptionistId, RedirectAttributes ra) {
        Receptionist r = recRepo.findById(receptionistId).orElseThrow();
        r.setApproved(true);
        r.setActive(true);
        recRepo.save(r);
        ra.addFlashAttribute("message", "Receptionist approved.");
        ra.addFlashAttribute("messageType", "success");
        return "redirect:/admin/approvals";
    }

    @PostMapping("/reject-receptionist")
    public String rejectReceptionistFromApprovals(@RequestParam Long receptionistId, RedirectAttributes ra) {
        recRepo.deleteById(receptionistId);
        ra.addFlashAttribute("message", "Receptionist rejected & removed.");
        ra.addFlashAttribute("messageType", "success");
        return "redirect:/admin/approvals";
    }

    @PostMapping("/approve-lab-tech")
    public String approveLabTechFromApprovals(@RequestParam Long labTechId, RedirectAttributes ra) {
        LabTechnician l = labTechRepo.findById(labTechId).orElseThrow();
        l.setApproved(true);
        l.setActive(true);
        labTechRepo.save(l);
        ra.addFlashAttribute("message", "Lab Technician approved.");
        ra.addFlashAttribute("messageType", "success");
        return "redirect:/admin/approvals";
    }

    @PostMapping("/reject-lab-tech")
    public String rejectLabTechFromApprovals(@RequestParam Long labTechId, RedirectAttributes ra) {
        labTechRepo.deleteById(labTechId);
        ra.addFlashAttribute("message", "Lab Technician rejected & removed.");
        ra.addFlashAttribute("messageType", "success");
        return "redirect:/admin/approvals";
    }

    /* ==========================================================
       AJAX INLINE UPDATE ENDPOINTS (JSON)
       ========================================================== */

    // ---------- DOCTORS (AJAX) ----------
    @PostMapping(
            value = "/api/doctors/{id}",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateDoctorAjax(@PathVariable Long id,
                                                                @RequestParam String fullName,
                                                                @RequestParam String email,
                                                                @RequestParam String specialization,
                                                                @RequestParam String licenseNumber,
                                                                @RequestParam(required = false) String phone) {
        try {
            Doctor d = doctorRepo.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Doctor not found"));

            if (!d.getEmail().equalsIgnoreCase(email) && doctorRepo.existsByEmail(email)) {
                return ResponseEntity.badRequest().body(error("Email already exists"));
            }
            if (!d.getLicenseNumber().equalsIgnoreCase(licenseNumber) && doctorRepo.existsByLicenseNumber(licenseNumber)) {
                return ResponseEntity.badRequest().body(error("License number already exists"));
            }

            d.setFullName(fullName);
            d.setEmail(email);
            d.setSpecialization(specialization);
            d.setLicenseNumber(licenseNumber);
            d.setPhone(phone);

            Doctor saved = doctorRepo.save(d);

            Map<String, Object> dto = new HashMap<>();
            dto.put("id", saved.getId());
            dto.put("fullName", saved.getFullName());
            dto.put("email", saved.getEmail());
            dto.put("specialization", saved.getSpecialization());
            dto.put("licenseNumber", saved.getLicenseNumber());
            dto.put("phone", saved.getPhone());

            Map<String, Object> resp = new HashMap<>();
            resp.put("ok", true);
            resp.put("doctor", dto);

            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(error(e.getMessage()));
        }
    }

    // ---------- PATIENTS (AJAX) ----------
    @PostMapping(
            value = "/api/patients/{id}",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updatePatientAjax(@PathVariable Long id,
                                                                 @RequestParam String fullName,
                                                                 @RequestParam String email,
                                                                 @RequestParam String phone,
                                                                 @RequestParam String gender,
                                                                 @RequestParam(required = false) String dateOfBirth,
                                                                 @RequestParam(required = false) String address) {
        try {
            Patient p = patientRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Patient not found"));

            if (!p.getEmail().equalsIgnoreCase(email) && patientRepository.existsByEmail(email)) {
                return ResponseEntity.badRequest().body(error("Email already exists"));
            }

            p.setFullName(fullName);
            p.setEmail(email);
            p.setPhone(phone);
            p.setGender(gender == null ? null : gender.trim().toUpperCase());

            // DOB optional: keep old if blank; validate format if provided
            if (dateOfBirth != null && !dateOfBirth.trim().isEmpty()) {
                try {
                    p.setDateOfBirth(LocalDate.parse(dateOfBirth.trim())); // expects yyyy-MM-dd
                } catch (Exception ex) {
                    return ResponseEntity.badRequest().body(error("Invalid date. Use yyyy-MM-dd."));
                }
            }
            // else leave existing date as-is

            p.setAddress(address);

            Patient saved = patientRepository.save(p);

            Map<String, Object> dto = new HashMap<>();
            dto.put("id", saved.getId());
            dto.put("fullName", saved.getFullName());
            dto.put("email", saved.getEmail());
            dto.put("phone", saved.getPhone());
            dto.put("gender", saved.getGender());
            dto.put("dateOfBirth", saved.getDateOfBirth() == null ? null : saved.getDateOfBirth().toString());
            dto.put("address", saved.getAddress());

            Map<String, Object> resp = new HashMap<>();
            resp.put("ok", true);
            resp.put("patient", dto);

            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(error(e.getMessage()));
        }
    }

    // ---------- RECEPTIONISTS (AJAX) ----------
    @PostMapping(
            value = "/api/receptionists/{id}",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateReceptionistAjax(@PathVariable Long id,
                                                                      @RequestParam String fullName,
                                                                      @RequestParam String email,
                                                                      @RequestParam String phone,
                                                                      @RequestParam(required = false) String address) {
        try {
            Receptionist r = recRepo.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Receptionist not found"));

            if (!r.getEmail().equalsIgnoreCase(email) && recRepo.existsByEmail(email)) {
                return ResponseEntity.badRequest().body(error("Email already exists"));
            }

            r.setFullName(fullName);
            r.setEmail(email);
            r.setPhone(phone);
            r.setAddress(address);

            Receptionist saved = recRepo.save(r);

            Map<String, Object> dto = new HashMap<>();
            dto.put("id", saved.getId());
            dto.put("fullName", saved.getFullName());
            dto.put("email", saved.getEmail());
            dto.put("phone", saved.getPhone());
            dto.put("address", saved.getAddress());

            Map<String, Object> resp = new HashMap<>();
            resp.put("ok", true);
            resp.put("receptionist", dto);

            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(error(e.getMessage()));
        }
    }

    /* ---------------- helpers ---------------- */
    private Map<String, Object> error(String message) {
        Map<String, Object> err = new HashMap<>();
        err.put("ok", false);
        err.put("message", message);
        return err;
    }
}
