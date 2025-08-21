CREATE TABLE IF NOT EXISTS doctors (
                                       id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                       full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    specialization VARCHAR(100) NOT NULL,
    license_number VARCHAR(50) NOT NULL UNIQUE,
    phone VARCHAR(20),
    address VARCHAR(255),
    qualifications TEXT,
    hospital_affiliation VARCHAR(255),
    approved BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    );

CREATE TABLE IF NOT EXISTS appointments (
                                            id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                            doctor_id BIGINT NOT NULL,
                                            patient_name VARCHAR(100) NOT NULL,
    appointment_time DATETIME NOT NULL,
    reason TEXT,
    diagnosis TEXT,
    notes TEXT,
    FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS availability (
                                            id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                            doctor_id BIGINT NOT NULL,
                                            date DATE NOT NULL,
                                            start_time TIME NOT NULL,
                                            end_time TIME NOT NULL,
                                            FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS lab_tests (
                                         id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                         appointment_id BIGINT NOT NULL,
                                         test_type VARCHAR(100) NOT NULL,
    test_details TEXT,
    status ENUM('REQUESTED', 'IN_PROGRESS', 'COMPLETED') DEFAULT 'REQUESTED',
    requested_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    completed_at DATETIME,
    FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE CASCADE
    );