package com.opdlive.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.opdlive.service.ClinicServiceService;

@Controller
public class HomeController {

    private final ClinicServiceService clinicServiceService;

    public HomeController(ClinicServiceService clinicServiceService) {
        this.clinicServiceService = clinicServiceService;
    }

    @GetMapping({"/", "/home"})
    public String home(Model model) {
        model.addAttribute("services", clinicServiceService.getActiveServices());
        return "home";
    }

    @GetMapping("/services")
    public String publicServices(Model model) {
        model.addAttribute("services", clinicServiceService.getActiveServices());
        return "home";
    }
}
