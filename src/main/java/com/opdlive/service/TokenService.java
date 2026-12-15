package com.opdlive.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.opdlive.dto.DashboardStats;
import com.opdlive.entity.AppUser;
import com.opdlive.entity.ClinicService;
import com.opdlive.entity.Token;
import com.opdlive.enums.Role;
import com.opdlive.enums.TokenStatus;
import com.opdlive.exception.InvalidOperationException;
import com.opdlive.exception.ResourceNotFoundException;
import com.opdlive.exception.UnauthorizedAccessException;
import com.opdlive.repository.TokenRepository;

@Service
public class TokenService {

    // Average consultation time assumed per patient (used for expected wait time)
    private static final int MINUTES_PER_PATIENT = 10;

    // A token is "active" while the patient is still waiting or currently called
    private static final List<TokenStatus> ACTIVE_STATUSES = List.of(TokenStatus.WAITING, TokenStatus.CALLED);

    private final TokenRepository tokenRepository;
    private final AppUserService userService;
    private final ClinicServiceService clinicServiceService;

    public TokenService(
            TokenRepository tokenRepository,
            AppUserService userService,
            ClinicServiceService clinicServiceService) {
        this.tokenRepository = tokenRepository;
        this.userService = userService;
        this.clinicServiceService = clinicServiceService;
    }

    // Book a token for today
    @Transactional
    public Token bookToken(Long patientId, Long serviceId) {
        return bookToken(patientId, serviceId, LocalDate.now());
    }

    // Book a token for a specific date (validates date, active service, and 1 active token per day)
    @Transactional
    public Token bookToken(Long patientId, Long serviceId, LocalDate visitDate) {
        LocalDate targetDate = (visitDate != null) ? visitDate : LocalDate.now();
        if (targetDate.isBefore(LocalDate.now())) {
            throw new InvalidOperationException("Visit date cannot be in the past");
        }

        // Allow only one active token per patient per day
        boolean alreadyBooked = tokenRepository.existsByPatientIdAndVisitDateAndStatusIn(
                patientId, targetDate, ACTIVE_STATUSES);
        if (alreadyBooked) {
            throw new InvalidOperationException("You already have an active token booked for " + targetDate);
        }

        AppUser patient = userService.getUserById(patientId);
        ClinicService clinicService = clinicServiceService.getServiceById(serviceId);

        if (!clinicService.isActive()) {
            throw new InvalidOperationException(
                    "Selected clinic service '" + clinicService.getServiceName() + "' is currently unavailable");
        }

        // Find the highest token number for this service on this date, then add 1
        List<Token> existingTokens = tokenRepository.findByVisitDateAndClinicServiceId(targetDate, serviceId);
        int maxNumber = 0;
        for (Token existing : existingTokens) {
            if (existing.getTokenNumber() != null && existing.getTokenNumber() > maxNumber) {
                maxNumber = existing.getTokenNumber();
            }
        }

        Token token = new Token();
        token.setPatient(patient);
        token.setClinicService(clinicService);
        token.setTokenNumber(maxNumber + 1);
        token.setVisitDate(targetDate);
        token.setStatus(TokenStatus.WAITING);
        token.setCreatedAt(LocalDateTime.now());

        return tokenRepository.save(token);
    }

    // Helper for controllers/REST where we have the logged-in user's email
    @Transactional
    public Token bookTokenForEmail(String email, Long serviceId, LocalDate visitDate) {
        AppUser patient = userService.getByEmailOrThrow(email);
        return bookToken(patient.getId(), serviceId, visitDate);
    }

    // Get all tokens booked by a patient (newest first)
    public List<Token> getPatientTokens(Long patientId) {
        return tokenRepository.findByPatientIdOrderByVisitDateDescCreatedAtDesc(patientId);
    }

    public List<Token> getPatientTokensByEmail(String email) {
        AppUser patient = userService.getByEmailOrThrow(email);
        return getPatientTokens(patient.getId());
    }

    // Get the patient's active token for today (WAITING or CALLED), if any
    public Optional<Token> getPatientActiveTokenToday(Long patientId) {
        return tokenRepository.findFirstByPatientIdAndVisitDateAndStatusInOrderByCreatedAtDesc(
                patientId, LocalDate.now(), ACTIVE_STATUSES);
    }

    // Count how many active patients are ahead of this token in the same service queue
    public long getPatientsAhead(Token token) {
        if (token == null || token.getStatus() != TokenStatus.WAITING) {
            return 0;
        }
        return tokenRepository.countByVisitDateAndClinicServiceIdAndStatusInAndTokenNumberLessThan(
                token.getVisitDate(),
                token.getClinicService().getId(),
                ACTIVE_STATUSES,
                token.getTokenNumber());
    }

    // Estimate waiting time = patients ahead * 10 minutes
    public long getEstimatedWaitMinutes(Token token) {
        return getPatientsAhead(token) * MINUTES_PER_PATIENT;
    }

    public Token getTokenById(Long tokenId) {
        return tokenRepository.findWithDetailsById(tokenId)
                .orElseThrow(() -> new ResourceNotFoundException("Token not found with ID: " + tokenId));
    }

    // Patients can only view their own tokens; Admins can view any token
    public Token getTokenByIdForUser(Long tokenId, String requesterEmail) {
        Token token = getTokenById(tokenId);
        AppUser requester = userService.getByEmailOrThrow(requesterEmail);
        if (requester.getRole() != Role.ADMIN && !token.getPatient().getId().equals(requester.getId())) {
            throw new UnauthorizedAccessException("You are not authorized to access this token");
        }
        return token;
    }

    public List<Token> getAllTokens() {
        return tokenRepository.findAllByOrderByVisitDateDescTokenNumberAsc();
    }

    // Get queue for a date, optionally filtered by service
    public List<Token> getDailyQueue(LocalDate date, Long serviceId) {
        LocalDate targetDate = (date != null) ? date : LocalDate.now();
        if (serviceId != null) {
            return tokenRepository.findByVisitDateAndClinicServiceIdOrderByTokenNumberAsc(targetDate, serviceId);
        }
        return tokenRepository.findByVisitDateOrderByTokenNumberAscCreatedAtAsc(targetDate);
    }

    // Find the first WAITING patient in queue and change status to CALLED
    @Transactional
    public Token callNextPatient(LocalDate date, Long serviceId) {
        LocalDate targetDate = (date != null) ? date : LocalDate.now();

        Optional<Token> nextWaiting;
        if (serviceId != null) {
            nextWaiting = tokenRepository.findFirstByVisitDateAndClinicServiceIdAndStatusOrderByTokenNumberAscCreatedAtAsc(
                    targetDate, serviceId, TokenStatus.WAITING);
        } else {
            nextWaiting = tokenRepository.findFirstByVisitDateAndStatusOrderByTokenNumberAscCreatedAtAsc(
                    targetDate, TokenStatus.WAITING);
        }

        Token token = nextWaiting.orElseThrow(
                () -> new InvalidOperationException("No waiting patients found in the queue for " + targetDate));

        return updateTokenStatus(token.getId(), TokenStatus.CALLED);
    }

    // Update token status using simple if-else rules:
    // WAITING -> CALLED or CANCELLED
    // CALLED  -> COMPLETED or CANCELLED
    @Transactional
    public Token updateTokenStatus(Long tokenId, TokenStatus newStatus) {
        Token token = getTokenById(tokenId);
        TokenStatus current = token.getStatus();

        boolean validTransition = false;
        if (current == TokenStatus.WAITING
                && (newStatus == TokenStatus.CALLED || newStatus == TokenStatus.CANCELLED)) {
            validTransition = true;
        } else if (current == TokenStatus.CALLED
                && (newStatus == TokenStatus.COMPLETED || newStatus == TokenStatus.CANCELLED)) {
            validTransition = true;
        }

        if (!validTransition) {
            throw new InvalidOperationException(
                    "Invalid status transition from " + current + " to " + newStatus);
        }

        token.setStatus(newStatus);
        return tokenRepository.save(token);
    }

    @Transactional
    public void deleteToken(Long tokenId) {
        Token token = getTokenById(tokenId);
        tokenRepository.delete(token);
    }

    // Summary counts shown on Admin Dashboard
    public DashboardStats getDashboardStats() {
        LocalDate today = LocalDate.now();
        return new DashboardStats(
                userService.countPatients(),
                clinicServiceService.countAllServices(),
                clinicServiceService.countActiveServices(),
                tokenRepository.countByVisitDate(today),
                tokenRepository.countByVisitDateAndStatus(today, TokenStatus.WAITING),
                tokenRepository.countByVisitDateAndStatus(today, TokenStatus.CALLED),
                tokenRepository.countByVisitDateAndStatus(today, TokenStatus.COMPLETED),
                tokenRepository.countByVisitDateAndStatus(today, TokenStatus.CANCELLED)
        );
    }
}
