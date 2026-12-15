package com.opdlive.rest;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.opdlive.dto.TokenBookingRequest;
import com.opdlive.dto.TokenResponse;
import com.opdlive.dto.TokenStatusUpdateRequest;
import com.opdlive.entity.Token;
import com.opdlive.service.TokenService;

import jakarta.validation.Valid;

/**
 * REST APIs for OPD Token booking and queue management (used with Postman + JWT).
 */
@RestController
@RequestMapping("/api/tokens")
public class TokenRestController {

    private final TokenService tokenService;

    public TokenRestController(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    // Patient books a token (requires valid JWT)
    @PostMapping
    public ResponseEntity<TokenResponse> bookToken(
            @Valid @RequestBody TokenBookingRequest request,
            Authentication authentication) {
        LocalDate visitDate = (request.getVisitDate() != null) ? request.getVisitDate() : LocalDate.now();
        Token booked = tokenService.bookTokenForEmail(authentication.getName(), request.getServiceId(), visitDate);
        return ResponseEntity.status(HttpStatus.CREATED).body(TokenResponse.fromEntity(booked));
    }

    // Logged-in patient gets their own token list
    @GetMapping("/my")
    public ResponseEntity<List<TokenResponse>> getMyTokens(Authentication authentication) {
        List<TokenResponse> tokens = tokenService.getPatientTokensByEmail(authentication.getName())
                .stream()
                .map(TokenResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(tokens);
    }

    // Get a single token by ID (patient can only view own token; admin can view any)
    @GetMapping("/{id}")
    public ResponseEntity<TokenResponse> getTokenById(
            @PathVariable Long id,
            Authentication authentication) {
        Token token = tokenService.getTokenByIdForUser(id, authentication.getName());
        return ResponseEntity.ok(TokenResponse.fromEntity(token));
    }

    // Admin gets all tokens or filters by date/serviceId
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<TokenResponse>> getTokens(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long serviceId) {
        List<Token> tokens = (date != null || serviceId != null)
                ? tokenService.getDailyQueue(date, serviceId)
                : tokenService.getAllTokens();
        return ResponseEntity.ok(tokens.stream().map(TokenResponse::fromEntity).toList());
    }

    // Admin calls the next WAITING patient in queue
    @PutMapping("/call-next")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TokenResponse> callNextPatient(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long serviceId) {
        Token called = tokenService.callNextPatient(date, serviceId);
        return ResponseEntity.ok(TokenResponse.fromEntity(called));
    }

    // Admin updates a token status (CALLED, COMPLETED, CANCELLED)
    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TokenResponse> updateTokenStatus(
            @PathVariable Long id,
            @Valid @RequestBody TokenStatusUpdateRequest request) {
        Token updated = tokenService.updateTokenStatus(id, request.getStatus());
        return ResponseEntity.ok(TokenResponse.fromEntity(updated));
    }

    // Admin deletes a token by ID
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteToken(@PathVariable Long id) {
        tokenService.deleteToken(id);
        return ResponseEntity.noContent().build();
    }
}
