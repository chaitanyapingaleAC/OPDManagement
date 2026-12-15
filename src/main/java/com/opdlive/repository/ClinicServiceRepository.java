package com.opdlive.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.opdlive.entity.ClinicService;

public interface ClinicServiceRepository extends JpaRepository<ClinicService, Long> {

    List<ClinicService> findByActiveTrue();

    List<ClinicService> findByActiveTrueOrderByServiceNameAsc();

    List<ClinicService> findAllByOrderByServiceNameAsc();

    boolean existsByServiceName(String serviceName);

    boolean existsByServiceNameIgnoreCase(String serviceName);

    boolean existsByServiceNameIgnoreCaseAndIdNot(String serviceName, Long id);

    long countByActiveTrue();
}
