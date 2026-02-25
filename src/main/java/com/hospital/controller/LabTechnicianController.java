package com.hospital.controller;

import com.hospital.model.LabTest;
import com.hospital.model.LabTechnician;
import com.hospital.service.LabTestService;
import com.hospital.service.LabTechnicianService;
import com.hospital.repository.LabTechnicianRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Path;

@Controller
@RequestMapping("/lab-tech")
public class LabTechnicianController {

    private final LabTestService labTestService;
    private final LabTechnicianRepository labTechnicianRepository;
    private final LabTechnicianService labTechnicianService;

    public LabTechnicianController(LabTestService labTestService,
                                   LabTechnicianRepository labTechnicianRepository,
                                   LabTechnicianService labTechnicianService) {
        this.labTestService = labTestService;
        this.labTechnicianRepository = labTechnicianRepository;
        this.labTechnicianService = labTechnicianService;
    }

    /** ---------------- COMMON ATTRIBUTE ---------------- */
    @ModelAttribute
    public void addAttributes(Model model) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
                String email = auth.getName();
                LabTechnician labTech = labTechnicianRepository.findByEmail(email)
                        .orElseThrow(() -> new RuntimeException("Lab Technician not found"));
                model.addAttribute("currentLabTech", labTech);
            }
        } catch (Exception e) {
            // Log warning if needed
        }
    }

    // Dashboard list (queue first)
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        try {
            model.addAttribute("queue", labTestService.getQueue());
            model.addAttribute("all", labTestService.getAll());
            return "lab-technician/dashboard";
        } catch (Exception e) {
            model.addAttribute("error", "Error loading dashboard: " + e.getMessage());
            return "lab-technician/dashboard";
        }
    }

    // Delete test
    @PostMapping("/tests/{id}/delete")
    public String deleteTest(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            labTestService.deleteTest(id);
            redirectAttributes.addFlashAttribute("message", "Test deleted successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error deleting test: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/lab-tech/dashboard";
    }

    // Accept
    @PostMapping("/tests/{id}/accept")
    public String accept(@PathVariable Long id, @RequestParam(required = false) String technicianName,
                         RedirectAttributes redirectAttributes) {
        try {
            labTestService.accept(id, technicianName != null ? technicianName : "Lab Technician");
            redirectAttributes.addFlashAttribute("message", "Test accepted successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error accepting test: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/lab-tech/dashboard";
    }

    // Start/In progress
    @PostMapping("/tests/{id}/start")
    public String start(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            labTestService.start(id);
            redirectAttributes.addFlashAttribute("message", "Test marked as in progress!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error starting test: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/lab-tech/dashboard";
    }

    // Complete + Upload
    @PostMapping(value = "/tests/{id}/complete", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String complete(@PathVariable Long id,
                           @RequestParam(required = false) String resultSummary,
                           @RequestParam(required = false) MultipartFile reportFile,
                           RedirectAttributes redirectAttributes) {
        try {
            labTestService.complete(id, resultSummary, reportFile);
            redirectAttributes.addFlashAttribute("message", "Test completed successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error completing test: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/lab-tech/dashboard";
    }

    // Send to doctor
    @PostMapping("/tests/{id}/send")
    public String sendToDoctor(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            labTestService.sendToDoctor(id);
            redirectAttributes.addFlashAttribute("message", "Report sent to doctor!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error sending report: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/lab-tech/dashboard";
    }

    // Download report (for doctor/tech)
    @GetMapping("/tests/{id}/report")
    public void download(@PathVariable Long id, HttpServletResponse response) throws IOException {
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

    /** ---------------- PROFILE ---------------- */
    @GetMapping("/profile")
    public String profileForm(Model model) {
        LabTechnician labTech = (LabTechnician) model.getAttribute("currentLabTech");
        model.addAttribute("labTechnician", labTech);
        return "lab-technician/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@ModelAttribute LabTechnician updatedLabTech,
                                RedirectAttributes redirectAttributes,
                                @ModelAttribute("currentLabTech") LabTechnician currentLabTech) {
        try {
            // Update the current lab technician with new data
            currentLabTech.setFullName(updatedLabTech.getFullName());
            currentLabTech.setPhone(updatedLabTech.getPhone());
            currentLabTech.setEmail(updatedLabTech.getEmail());

            labTechnicianRepository.save(currentLabTech);
            redirectAttributes.addFlashAttribute("message", "Profile updated successfully!");
            redirectAttributes.addFlashAttribute("messageType", "success");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error updating profile: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/lab-tech/profile";
    }

    /** ---------------- PASSWORD RESET ---------------- */
    @GetMapping("/reset-password")
    public String resetPasswordForm(Model model) {
        return "lab-technician/reset_password";
    }

    @PostMapping("/reset-password")
    public String resetPassword(@RequestParam String currentPassword,
                                @RequestParam String newPassword,
                                @RequestParam String confirmPassword,
                                RedirectAttributes redirectAttributes,
                                @ModelAttribute("currentLabTech") LabTechnician currentLabTech) {
        try {
            // Validate passwords
            if (!newPassword.equals(confirmPassword)) {
                redirectAttributes.addFlashAttribute("message", "New password and confirm password do not match!");
                redirectAttributes.addFlashAttribute("messageType", "error");
                return "redirect:/lab-tech/reset-password";
            }

            // Change password using service
            boolean passwordChanged = labTechnicianService.changePassword(currentLabTech.getId(), currentPassword, newPassword);

            if (passwordChanged) {
                redirectAttributes.addFlashAttribute("message", "Password changed successfully!");
                redirectAttributes.addFlashAttribute("messageType", "success");
            } else {
                redirectAttributes.addFlashAttribute("message", "Current password is incorrect!");
                redirectAttributes.addFlashAttribute("messageType", "error");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Error changing password: " + e.getMessage());
            redirectAttributes.addFlashAttribute("messageType", "error");
        }
        return "redirect:/lab-tech/reset-password";
    }
}