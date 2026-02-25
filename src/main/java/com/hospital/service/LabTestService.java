// src/main/java/com/hospital/service/LabTestService.java
package com.hospital.service;

import com.hospital.model.LabTest;
import com.hospital.repository.LabTestRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class LabTestService {

    private final LabTestRepository labTestRepository;
    private final Path uploadRoot;

    public LabTestService(LabTestRepository labTestRepository) throws IOException {
        this.labTestRepository = labTestRepository;
        this.uploadRoot = Paths.get("uploads", "lab-reports").toAbsolutePath().normalize();
        Files.createDirectories(this.uploadRoot);
    }

    public List<LabTest> getQueue() {
        return labTestRepository.findAllByOrderByRequestedAtAsc();
    }

    public List<LabTest> getAll() {
        return labTestRepository.findAllByOrderByRequestedAtDesc();
    }

    public Optional<LabTest> get(Long id) {
        return labTestRepository.findById(id);
    }

    public LabTest accept(Long id, String technicianName) {
        LabTest t = labTestRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Lab test not found"));

        if (t.getStatus() == null) {
            t.setStatus("REQUESTED");
        }

        if ("REQUESTED".equalsIgnoreCase(t.getStatus())) {
            t.setStatus("ACCEPTED");
            t.setTechnicianName(technicianName != null ? technicianName : "Lab Technician");
            return labTestRepository.save(t);
        }
        return t;
    }

    public LabTest start(Long id) {
        LabTest t = labTestRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Lab test not found"));

        if (t.getStatus() == null) {
            t.setStatus("REQUESTED");
        }

        if ("REQUESTED".equalsIgnoreCase(t.getStatus()) || "ACCEPTED".equalsIgnoreCase(t.getStatus())) {
            t.setStatus("IN_PROGRESS");
            return labTestRepository.save(t);
        }
        return t;
    }

    public LabTest complete(Long id, String resultSummary, MultipartFile reportFile) throws IOException {
        LabTest t = labTestRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Lab test not found"));

        if (t.getStatus() == null) {
            t.setStatus("REQUESTED");
        }

        if ("IN_PROGRESS".equalsIgnoreCase(t.getStatus()) || "ACCEPTED".equalsIgnoreCase(t.getStatus())) {
            if (reportFile != null && !reportFile.isEmpty()) {
                String fileName = "labtest-" + id + "-" + System.currentTimeMillis() + getFileExtension(reportFile.getOriginalFilename());
                Path target = uploadRoot.resolve(fileName);
                Files.copy(reportFile.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
                t.setReportFilePath(target.toString());
            }

            t.setResultSummary(resultSummary);
            t.setStatus("COMPLETED");
            t.setCompletedAt(LocalDateTime.now());
            return labTestRepository.save(t);
        }
        return t;
    }

    public LabTest sendToDoctor(Long id) {
        LabTest t = labTestRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Lab test not found"));

        if ("COMPLETED".equalsIgnoreCase(t.getStatus())) {
            t.setStatus("SENT_TO_DOCTOR");
            return labTestRepository.save(t);
        }
        return t;
    }

    public Path getReportPath(Long id) {
        LabTest t = labTestRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Lab test not found"));
        return t.getReportFilePath() == null ? null : Paths.get(t.getReportFilePath());
    }

    // New delete method
    public void deleteTest(Long id) {
        LabTest test = labTestRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Lab test not found"));

        // Delete associated report file if exists
        if (test.getReportFilePath() != null && !test.getReportFilePath().isEmpty()) {
            try {
                Path filePath = Paths.get(test.getReportFilePath());
                Files.deleteIfExists(filePath);
            } catch (IOException e) {
                System.err.println("Error deleting report file: " + e.getMessage());
            }
        }

        labTestRepository.delete(test);
    }

    private String getFileExtension(String filename) {
        if (filename == null) return ".dat";
        int lastIndex = filename.lastIndexOf(".");
        if (lastIndex == -1) return ".dat";
        return filename.substring(lastIndex).toLowerCase();
    }
}
