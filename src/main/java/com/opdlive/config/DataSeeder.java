package com.opdlive.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.opdlive.entity.AppUser;
import com.opdlive.entity.ClinicService;
import com.opdlive.enums.Role;
import com.opdlive.repository.AppUserRepository;
import com.opdlive.repository.ClinicServiceRepository;

@Component
public class DataSeeder implements CommandLineRunner {

    private final AppUserRepository userRepository;
    private final ClinicServiceRepository serviceRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.name}")
    private String adminName;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Value("${app.admin.mobile}")
    private String adminMobile;

    public DataSeeder(
            AppUserRepository userRepository,
            ClinicServiceRepository serviceRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.serviceRepository = serviceRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedDefaultAdmin();
        seedSampleServices();
    }

    private void seedDefaultAdmin() {
        String normalizedEmail = adminEmail.trim().toLowerCase();
        if (userRepository.findByEmail(normalizedEmail).isEmpty()) {
            AppUser admin = new AppUser();
            admin.setName(adminName);
            admin.setEmail(normalizedEmail);
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setMobile(adminMobile);
            admin.setRole(Role.ADMIN);
            userRepository.save(admin);
        }
    }

    private void seedSampleServices() {
        if (serviceRepository.count() > 0) {
            return;
        }

        List<ClinicService> defaults = List.of(
                createService("General Medicine",
                        "Primary outpatient consultation for fever, infections, blood pressure, and routine checkups."),
                createService("Pediatrics",
                        "Specialized child health consultation, growth monitoring, and immunization guidance."),
                createService("Orthopedics",
                        "Consultation for bone, joint, spine pain, sprains, and fracture follow-ups."),
                createService("Dermatology",
                        "Diagnosis and outpatient care for skin, hair, allergy, and nail conditions."),
                createService("Dental Care",
                        "Routine dental checkups, scaling advice, toothache evaluation, and oral hygiene care.")
        );
        serviceRepository.saveAll(defaults);
    }

    private ClinicService createService(String name, String description) {
        ClinicService service = new ClinicService();
        service.setServiceName(name);
        service.setDescription(description);
        service.setActive(true);
        return service;
    }
}
