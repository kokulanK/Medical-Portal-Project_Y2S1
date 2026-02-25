// src/main/java/com/hospital/model/LabTest.java
package com.hospital.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "lab_tests")
public class LabTest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "appointment_id", nullable = false)
    private Appointment appointment;

    @Column(nullable = false)
    private String testType;

    private String testDetails;

    @Column(nullable = false)
    private String status; // REQUESTED, ACCEPTED, IN_PROGRESS, COMPLETED, SENT_TO_DOCTOR, REJECTED

    private LocalDateTime requestedAt;
    private LocalDateTime completedAt;

    // Optional extras used by the lab-tech flow
    private String technicianName;         // or technicianId if you have users
    @Column(length = 2000)
    private String resultSummary;          // quick notes
    private String reportFilePath;         // server-side path for uploaded file

    public LabTest() {}

    // ===== Getters & Setters (ALL FIELDS) =====
    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }

    public Appointment getAppointment() {
        return appointment;
    }
    public void setAppointment(Appointment appointment) {
        this.appointment = appointment;
    }

    public String getTestType() {
        return testType;
    }
    public void setTestType(String testType) {
        this.testType = testType;
    }

    public String getTestDetails() {
        return testDetails;
    }
    public void setTestDetails(String testDetails) {
        this.testDetails = testDetails;
    }

    public String getStatus() {
        return status;
    }
    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }
    public void setRequestedAt(LocalDateTime requestedAt) {
        this.requestedAt = requestedAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }
    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public String getTechnicianName() {
        return technicianName;
    }
    public void setTechnicianName(String technicianName) {
        this.technicianName = technicianName;
    }

    public String getResultSummary() {
        return resultSummary;
    }
    public void setResultSummary(String resultSummary) {
        this.resultSummary = resultSummary;
    }

    public String getReportFilePath() {
        return reportFilePath;
    }
    public void setReportFilePath(String reportFilePath) {
        this.reportFilePath = reportFilePath;
    }
}
