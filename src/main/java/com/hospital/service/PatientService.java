package com.hospital.service;

import com.hospital.model.Patient;
import com.hospital.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PatientService {

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder; // Make sure this is autowired

    // -------------------- Get Patient --------------------
    public java.util.Optional<Patient> getPatientByEmail(String email) {
        return patientRepository.findByEmail(email);
    }

    // -------------------- Save Patient --------------------
    public Patient savePatient(Patient patient) {
        return patientRepository.save(patient);
    }

    // -------------------- Delete Patient --------------------
    public void deletePatient(Patient patient) {
        patientRepository.delete(patient);
    }

    // -------------------- Update Password --------------------
    // FIXED: Remove the PasswordEncoder parameter since it's autowired
    public void updatePassword(Patient patient, String newPassword) {
        patient.setPassword(passwordEncoder.encode(newPassword));
        patientRepository.save(patient);
    }

    // -------------------- Register Patient --------------------
    // Also fix this method to use autowired passwordEncoder
    public Patient registerPatient(Patient patient) {
        patient.setPassword(passwordEncoder.encode(patient.getPassword()));
        return patientRepository.save(patient);
    }

    // -------------------- Available Slots --------------------
    public List<Map<String, Object>> getAvailableSlots() {
        String sql = "SELECT id, doctor_id, date, start_time, end_time, doctor_name, specialization " +
                "FROM doctor_availability WHERE is_available = true ORDER BY date, start_time";
        return jdbcTemplate.queryForList(sql);
    }

    // -------------------- Book Appointment --------------------
    @Transactional
    public void bookAppointment(Patient patient, Long availabilityId) {
        String sql = "SELECT * FROM doctor_availability WHERE id = ? AND is_available = true";
        Map<String, Object> slot = jdbcTemplate.queryForMap(sql, availabilityId);

        if (slot == null || slot.isEmpty()) {
            throw new RuntimeException("Slot not available");
        }

        LocalDateTime appointmentTime = ((Timestamp) slot.get("date")).toLocalDateTime()
                .withHour(((Time) slot.get("start_time")).toLocalTime().getHour())
                .withMinute(((Time) slot.get("start_time")).toLocalTime().getMinute());

        // Insert appointment
        String insert = "INSERT INTO appointments (appointment_id, doctor_id, patient_id, appointment_time, status) " +
                "VALUES (?, ?, ?, ?, ?)";
        jdbcTemplate.update(insert, UUID.randomUUID().toString(),
                slot.get("doctor_id"),
                patient.getId(),
                appointmentTime,
                "SCHEDULED");

        // Mark slot unavailable
        String update = "UPDATE doctor_availability SET is_available = false WHERE id = ?";
        jdbcTemplate.update(update, availabilityId);
    }

    // -------------------- Helper: Get Authenticated Email --------------------
    public String getAuthenticatedEmail() {
        return org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication().getName();
    }

    // -------------------- Check Email Existence --------------------
    public boolean emailExists(String email) {
        return patientRepository.existsByEmail(email);
    }
}