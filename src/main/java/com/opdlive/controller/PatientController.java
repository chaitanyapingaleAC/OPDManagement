package com.opdlive.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.opdlive.entity.AppUser;
import com.opdlive.entity.Token;
import com.opdlive.exception.InvalidOperationException;
import com.opdlive.service.AppUserService;
import com.opdlive.service.ClinicServiceService;
import com.opdlive.service.TokenService;

/**
 * Handles all web pages for logged-in patients (ROLE_USER).
 */
@Controller
@RequestMapping("/patient")
public class PatientController {

    private final AppUserService userService;
    private final ClinicServiceService clinicServiceService;
    private final TokenService tokenService;

    public PatientController(
            AppUserService userService,
            ClinicServiceService clinicServiceService,
            TokenService tokenService) {
        this.userService = userService;
        this.clinicServiceService = clinicServiceService;
        this.tokenService = tokenService;
    }

    // Patient home page: shows today's active token, expected waiting time, and recent tokens
    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        AppUser patient = userService.getByEmailOrThrow(authentication.getName());
        List<Token> history = tokenService.getPatientTokens(patient.getId());
        Token activeToken = tokenService.getPatientActiveTokenToday(patient.getId()).orElse(null);

        long patientsAhead = tokenService.getPatientsAhead(activeToken);
        long estimatedWaitMinutes = patientsAhead * 10;

        model.addAttribute("patient", patient);
        model.addAttribute("activeToken", activeToken);
        model.addAttribute("patientsAhead", patientsAhead);
        model.addAttribute("estimatedWaitMinutes", estimatedWaitMinutes);
        model.addAttribute("services", clinicServiceService.getActiveServices());
        model.addAttribute("recentTokens", history.stream().limit(5).toList());
        return "patient/dashboard";
    }

    // Lists all active clinic services for booking
    @GetMapping("/services")
    public String availableServices(Authentication authentication, Model model) {
        AppUser patient = userService.getByEmailOrThrow(authentication.getName());
        Token activeToken = tokenService.getPatientActiveTokenToday(patient.getId()).orElse(null);

        model.addAttribute("patient", patient);
        model.addAttribute("activeToken", activeToken);
        model.addAttribute("services", clinicServiceService.getActiveServices());
        return "patient/services";
    }

    // Shows the token booking form (service dropdown + visit date)
    @GetMapping("/book")
    public String showBookTokenForm(
            @RequestParam(required = false) Long serviceId,
            Authentication authentication,
            Model model) {
        AppUser patient = userService.getByEmailOrThrow(authentication.getName());
        Token activeToken = tokenService.getPatientActiveTokenToday(patient.getId()).orElse(null);

        model.addAttribute("patient", patient);
        model.addAttribute("activeToken", activeToken);
        model.addAttribute("services", clinicServiceService.getActiveServices());
        model.addAttribute("selectedServiceId", serviceId);
        model.addAttribute("today", LocalDate.now());
        return "patient/book-token";
    }

    // Submits a new token booking and redirects to the confirmation slip
    @PostMapping("/book")
    public String bookToken(
            @RequestParam Long serviceId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate visitDate,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        LocalDate targetDate = (visitDate != null) ? visitDate : LocalDate.now();
        try {
            Token booked = tokenService.bookTokenForEmail(authentication.getName(), serviceId, targetDate);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Your OPD token #" + booked.getTokenNumber() + " has been booked successfully.");
            return "redirect:/patient/booking-confirmation/" + booked.getId();
        } catch (InvalidOperationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/patient/book?serviceId=" + serviceId;
        }
    }

    // Displays the booked token slip
    @GetMapping("/booking-confirmation/{id}")
    public String bookingConfirmation(
            @PathVariable Long id,
            Authentication authentication,
            Model model) {
        Token token = tokenService.getTokenByIdForUser(id, authentication.getName());
        model.addAttribute("token", token);
        return "patient/booking-confirmation";
    }

    // Lists all past and current tokens for the logged-in patient
    @GetMapping("/history")
    public String tokenHistory(Authentication authentication, Model model) {
        AppUser patient = userService.getByEmailOrThrow(authentication.getName());
        model.addAttribute("patient", patient);
        model.addAttribute("tokens", tokenService.getPatientTokens(patient.getId()));
        return "patient/history";
    }
}
