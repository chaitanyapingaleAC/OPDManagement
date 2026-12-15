package com.opdlive.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.opdlive.entity.ClinicService;
import com.opdlive.exception.DuplicateResourceException;
import com.opdlive.service.ClinicServiceService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/admin/services")
public class ClinicServiceController {

    private final ClinicServiceService service;

    public ClinicServiceController(ClinicServiceService service) {
        this.service = service;
    }

    @GetMapping
    public String showServices(Model model) {
        model.addAttribute("services", service.getAllServices());
        return "admin/services";
    }

    @GetMapping("/add")
    public String showAddForm(Model model) {
        model.addAttribute("clinicService", new ClinicService());
        return "admin/add-service";
    }

    @PostMapping("/save")
    public String saveService(
            @Valid @ModelAttribute("clinicService") ClinicService clinicService,
            BindingResult result,
            RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            return "admin/add-service";
        }

        try {
            service.saveService(clinicService);
        } catch (DuplicateResourceException ex) {
            result.rejectValue("serviceName", "duplicate.service", ex.getMessage());
            return "admin/add-service";
        }

        redirectAttributes.addFlashAttribute("successMessage",
                "Clinic service '" + clinicService.getServiceName().trim() + "' added successfully.");
        return "redirect:/admin/services";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model) {
        ClinicService clinicService = service.getServiceById(id);
        model.addAttribute("clinicService", clinicService);
        return "admin/edit-service";
    }

    @PostMapping("/update")
    public String updateService(
            @Valid @ModelAttribute("clinicService") ClinicService clinicService,
            BindingResult result,
            RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            return "admin/edit-service";
        }

        try {
            service.saveService(clinicService);
        } catch (DuplicateResourceException ex) {
            result.rejectValue("serviceName", "duplicate.service", ex.getMessage());
            return "admin/edit-service";
        }

        redirectAttributes.addFlashAttribute("successMessage",
                "Clinic service '" + clinicService.getServiceName().trim() + "' updated successfully.");
        return "redirect:/admin/services";
    }

    @PostMapping("/delete/{id}")
    public String deleteService(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        service.deleteService(id);
        redirectAttributes.addFlashAttribute("successMessage", "Clinic service deactivated.");
        return "redirect:/admin/services";
    }

    @PostMapping("/activate/{id}")
    public String activateService(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        service.activateService(id);
        redirectAttributes.addFlashAttribute("successMessage", "Clinic service activated.");
        return "redirect:/admin/services";
    }
}
