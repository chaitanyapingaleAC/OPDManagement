package com.opdlive.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.opdlive.entity.Token;
import com.opdlive.enums.TokenStatus;
import com.opdlive.exception.InvalidOperationException;
import com.opdlive.service.ClinicServiceService;
import com.opdlive.service.TokenService;

/**
 * Handles admin dashboard and OPD queue management pages (ROLE_ADMIN).
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final TokenService tokenService;
    private final ClinicServiceService clinicServiceService;

    public AdminController(TokenService tokenService, ClinicServiceService clinicServiceService) {
        this.tokenService = tokenService;
        this.clinicServiceService = clinicServiceService;
    }

    // Admin home page: shows clinic statistics and today's tokens
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("stats", tokenService.getDashboardStats());
        model.addAttribute("todayTokens", tokenService.getDailyQueue(LocalDate.now(), null));
        return "admin/dashboard";
    }

    // Shows the daily OPD queue with optional date and service filters
    @GetMapping("/queue")
    public String dailyQueue(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long serviceId,
            Model model) {

        LocalDate selectedDate = (date != null) ? date : LocalDate.now();
        model.addAttribute("selectedDate", selectedDate);
        model.addAttribute("selectedServiceId", serviceId);
        model.addAttribute("services", clinicServiceService.getAllServices());
        model.addAttribute("tokens", tokenService.getDailyQueue(selectedDate, serviceId));
        return "admin/queue";
    }

    // Calls the next WAITING patient in queue
    @PostMapping("/queue/call-next")
    public String callNextPatient(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long serviceId,
            RedirectAttributes redirectAttributes) {

        LocalDate selectedDate = (date != null) ? date : LocalDate.now();
        try {
            Token called = tokenService.callNextPatient(selectedDate, serviceId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Called Token #" + called.getTokenNumber() + " (" + called.getPatient().getName()
                    + " - " + called.getClinicService().getServiceName() + ")");
        } catch (InvalidOperationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return buildQueueRedirect(selectedDate, serviceId);
    }

    // Updates a single token's status (CALLED, COMPLETED, or CANCELLED)
    @PostMapping("/queue/{id}/status")
    public String updateStatus(
            @PathVariable Long id,
            @RequestParam TokenStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long serviceId,
            RedirectAttributes redirectAttributes) {

        LocalDate selectedDate = (date != null) ? date : LocalDate.now();
        try {
            Token updated = tokenService.updateTokenStatus(id, status);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Token #" + updated.getTokenNumber() + " updated to " + updated.getStatus());
        } catch (InvalidOperationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return buildQueueRedirect(selectedDate, serviceId);
    }

    // Shows all tokens across all dates
    @GetMapping("/tokens")
    public String viewAllTokens(Model model) {
        model.addAttribute("tokens", tokenService.getAllTokens());
        return "admin/tokens";
    }

    private String buildQueueRedirect(LocalDate date, Long serviceId) {
        String redirect = "redirect:/admin/queue?date=" + date;
        if (serviceId != null) {
            redirect += "&serviceId=" + serviceId;
        }
        return redirect;
    }
}
