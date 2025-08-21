package com.hospital.controller;

import com.hospital.model.Doctor;
import com.hospital.repository.DoctorRepository;
import com.hospital.service.AdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final DoctorRepository doctorRepository;
    private final AdminService adminService;

    @Autowired
    public AdminController(DoctorRepository doctorRepository,
                           AdminService adminService) {
        this.doctorRepository = doctorRepository;
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public String adminDashboard(Model model) {
        List<Doctor> pendingDoctors = doctorRepository.findByApprovedFalse();
        model.addAttribute("pendingDoctors", pendingDoctors);
        return "admin/dashboard"; // thymeleaf template
    }

    @PostMapping("/approve-doctor")
    public String approveDoctor(@RequestParam Long doctorId) {
        adminService.approveDoctor(doctorId);
        return "redirect:/admin/dashboard?approved";
    }

    @PostMapping("/delete-doctor")
    public String deleteDoctor(@RequestParam Long doctorId) {
        adminService.deleteDoctor(doctorId);
        return "redirect:/admin/dashboard?deleted";
    }
}
