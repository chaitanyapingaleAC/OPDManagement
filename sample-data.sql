-- OPD Live - Sample SQL Setup Script
-- Safe to run multiple times: does NOT drop or delete existing tables or records.

CREATE DATABASE IF NOT EXISTS opd_management_db;
USE opd_management_db;

CREATE TABLE IF NOT EXISTS app_user (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(255) NOT NULL,
    mobile VARCHAR(255) NOT NULL,
    name VARCHAR(100) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'USER') DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_app_user_email (email)
);

CREATE TABLE IF NOT EXISTS clinic_service (
    id BIGINT NOT NULL AUTO_INCREMENT,
    active BIT(1) NOT NULL,
    description VARCHAR(500) DEFAULT NULL,
    service_name VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_clinic_service_name (service_name)
);

CREATE TABLE IF NOT EXISTS opd_token (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) DEFAULT NULL,
    status ENUM('CALLED', 'CANCELLED', 'COMPLETED', 'WAITING') DEFAULT NULL,
    token_number INT DEFAULT NULL,
    visit_date DATE DEFAULT NULL,
    service_id BIGINT DEFAULT NULL,
    patient_id BIGINT DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_opd_token_service FOREIGN KEY (service_id) REFERENCES clinic_service (id),
    CONSTRAINT fk_opd_token_patient FOREIGN KEY (patient_id) REFERENCES app_user (id)
);

-- Sample clinic services (active = b'1')
INSERT IGNORE INTO clinic_service (service_name, description, active) VALUES
('General Medicine', 'Primary outpatient consultation for fever, infections, blood pressure, and routine checkups.', b'1'),
('Pediatrics', 'Specialized child health consultation, growth monitoring, and immunization guidance.', b'1'),
('Orthopedics', 'Consultation for bone, joint, spine pain, sprains, and fracture follow-ups.', b'1'),
('Dermatology', 'Diagnosis and outpatient care for skin, hair, allergy, and nail conditions.', b'1'),
('Dental Care', 'Routine dental checkups, scaling advice, toothache evaluation, and oral hygiene care.', b'1');

-- Sample patient user
-- Email: patient@opdlive.com | Password: Patient@123
-- (Admin user admin@opdlive.com / Admin@123 is auto-seeded by DataSeeder on app startup)
INSERT IGNORE INTO app_user (name, email, password, mobile, role) VALUES
('Rahul Sharma', 'patient@opdlive.com', '$2a$10$EfgiFaIh..TvrdkTXqYKhu/4njkB4nB3B6OKXzhPOV0LFFAF4TZ5C', '9876543210', 'USER');

-- Sample OPD token for Rahul Sharma (inserted only if no token exists for him today)
INSERT INTO opd_token (token_number, visit_date, status, created_at, patient_id, service_id)
SELECT
    1,
    CURDATE(),
    'WAITING',
    NOW(),
    u.id,
    s.id
FROM app_user u
JOIN clinic_service s ON s.service_name = 'General Medicine'
WHERE u.email = 'patient@opdlive.com'
  AND NOT EXISTS (
      SELECT 1 FROM opd_token t
      WHERE t.patient_id = u.id AND t.visit_date = CURDATE()
  );
