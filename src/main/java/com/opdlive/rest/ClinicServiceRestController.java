package com.opdlive.rest;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.opdlive.entity.ClinicService;
import com.opdlive.service.ClinicServiceService;

@RestController
@RequestMapping("/api/services")
public class ClinicServiceRestController {

    private final ClinicServiceService clinicServiceService;

    public ClinicServiceRestController(ClinicServiceService clinicServiceService) {
        this.clinicServiceService = clinicServiceService;
    }

    @GetMapping
    public ResponseEntity<List<ClinicService>> getActiveServices() {
        return ResponseEntity.ok(clinicServiceService.getActiveServices());
    }
}
