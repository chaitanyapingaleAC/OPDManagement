package com.opdlive.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.opdlive.entity.ClinicService;
import com.opdlive.exception.DuplicateResourceException;
import com.opdlive.exception.ResourceNotFoundException;
import com.opdlive.repository.ClinicServiceRepository;

@Service
public class ClinicServiceService {

    private final ClinicServiceRepository serviceRepository;

    public ClinicServiceService(ClinicServiceRepository serviceRepository) {
        this.serviceRepository = serviceRepository;
    }

    @Transactional
    public ClinicService saveService(ClinicService service) {
        String trimmedName = service.getServiceName().trim();
        String trimmedDesc = service.getDescription() != null ? service.getDescription().trim() : null;

        if (service.getId() == null) {
            if (serviceRepository.existsByServiceNameIgnoreCase(trimmedName)) {
                throw new DuplicateResourceException("Clinic service '" + trimmedName + "' already exists");
            }
            service.setServiceName(trimmedName);
            service.setDescription(trimmedDesc);
            return serviceRepository.save(service);
        }

        ClinicService existing = getServiceById(service.getId());
        if (serviceRepository.existsByServiceNameIgnoreCaseAndIdNot(trimmedName, service.getId())) {
            throw new DuplicateResourceException("Clinic service '" + trimmedName + "' already exists");
        }

        existing.setServiceName(trimmedName);
        existing.setDescription(trimmedDesc);
        existing.setActive(service.isActive());
        return serviceRepository.save(existing);
    }

    public List<ClinicService> getAllServices() {
        return serviceRepository.findAllByOrderByServiceNameAsc();
    }

    public List<ClinicService> getActiveServices() {
        return serviceRepository.findByActiveTrueOrderByServiceNameAsc();
    }

    public ClinicService getServiceById(Long id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Clinic service not found with ID: " + id));
    }

    @Transactional
    public void deleteService(Long id) {
        ClinicService clinicService = getServiceById(id);
        clinicService.setActive(false);
        serviceRepository.save(clinicService);
    }

    @Transactional
    public void activateService(Long id) {
        ClinicService clinicService = getServiceById(id);
        clinicService.setActive(true);
        serviceRepository.save(clinicService);
    }

    public long countAllServices() {
        return serviceRepository.count();
    }

    public long countActiveServices() {
        return serviceRepository.countByActiveTrue();
    }
}
