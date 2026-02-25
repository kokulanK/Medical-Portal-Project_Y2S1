package com.hospital.model;

import jakarta.persistence.*;
import java.sql.Timestamp;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "doctors")
public class Doctor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String specialization;

    @Column(name = "license_number", nullable = false, unique = true)
    private String licenseNumber;

    private String phone;
    private String address;
    private String qualifications;

    @Column(name = "hospital_affiliation")
    private String hospitalAffiliation;

    @Column(nullable = false)
    private boolean approved = false;

    @Column(name = "created_at", updatable = false)
    private Timestamp createdAt;

    @OneToMany(mappedBy = "doctor", cascade = CascadeType.ALL)
    private Set<Appointment> appointments = new HashSet<>();

    @OneToMany(mappedBy = "doctor", cascade = CascadeType.ALL)
    private Set<Availability> availabilities = new HashSet<>();

    // Default constructor
    public Doctor() {
    }

    // Full constructor
    public Doctor(Long id, String fullName, String email, String password, String specialization, String licenseNumber,
                  String address, String phone, String qualifications, String hospitalAffiliation,
                  boolean approved, Timestamp createdAt, Set<Appointment> appointments, Set<Availability> availabilities) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.specialization = specialization;
        this.licenseNumber = licenseNumber;
        this.address = address;
        this.phone = phone;
        this.qualifications = qualifications;
        this.hospitalAffiliation = hospitalAffiliation;
        this.approved = approved;
        this.createdAt = createdAt;
        this.appointments = appointments;
        this.availabilities = availabilities;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getQualifications() { return qualifications; }
    public void setQualifications(String qualifications) { this.qualifications = qualifications; }

    public String getHospitalAffiliation() { return hospitalAffiliation; }
    public void setHospitalAffiliation(String hospitalAffiliation) { this.hospitalAffiliation = hospitalAffiliation; }

    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Set<Appointment> getAppointments() { return appointments; }
    public void setAppointments(Set<Appointment> appointments) { this.appointments = appointments; }

    public Set<Availability> getAvailabilities() { return availabilities; }
    public void setAvailabilities(Set<Availability> availabilities) { this.availabilities = availabilities; }
}