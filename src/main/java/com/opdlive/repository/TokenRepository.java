package com.opdlive.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.opdlive.entity.Token;
import com.opdlive.enums.TokenStatus;

public interface TokenRepository extends JpaRepository<Token, Long> {

    @EntityGraph(attributePaths = {"patient", "clinicService"})
    Optional<Token> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"patient", "clinicService"})
    List<Token> findByPatientId(Long patientId);

    @EntityGraph(attributePaths = {"patient", "clinicService"})
    List<Token> findByPatientIdOrderByVisitDateDescCreatedAtDesc(Long patientId);

    @EntityGraph(attributePaths = {"patient", "clinicService"})
    Optional<Token> findFirstByPatientIdAndVisitDateAndStatusInOrderByCreatedAtDesc(
            Long patientId, LocalDate visitDate, List<TokenStatus> statuses);

    List<Token> findByVisitDateAndClinicServiceId(LocalDate visitDate, Long serviceId);

    @EntityGraph(attributePaths = {"patient", "clinicService"})
    List<Token> findByVisitDateAndClinicServiceIdOrderByTokenNumberAsc(LocalDate visitDate, Long serviceId);

    @EntityGraph(attributePaths = {"patient", "clinicService"})
    List<Token> findByVisitDateAndStatus(LocalDate visitDate, TokenStatus status);

    @EntityGraph(attributePaths = {"patient", "clinicService"})
    List<Token> findByVisitDateOrderByTokenNumberAscCreatedAtAsc(LocalDate visitDate);

    @EntityGraph(attributePaths = {"patient", "clinicService"})
    List<Token> findAllByOrderByVisitDateDescTokenNumberAsc();

    @EntityGraph(attributePaths = {"patient", "clinicService"})
    Optional<Token> findFirstByVisitDateAndStatusOrderByTokenNumberAscCreatedAtAsc(
            LocalDate visitDate, TokenStatus status);

    @EntityGraph(attributePaths = {"patient", "clinicService"})
    Optional<Token> findFirstByVisitDateAndClinicServiceIdAndStatusOrderByTokenNumberAscCreatedAtAsc(
            LocalDate visitDate, Long serviceId, TokenStatus status);

    boolean existsByPatientIdAndVisitDateAndStatusIn(
            Long patientId, LocalDate visitDate, List<TokenStatus> statuses);

    long countByVisitDate(LocalDate visitDate);

    long countByVisitDateAndStatus(LocalDate visitDate, TokenStatus status);

    long countByVisitDateAndClinicServiceIdAndStatusInAndTokenNumberLessThan(
            LocalDate visitDate, Long serviceId, List<TokenStatus> statuses, Integer tokenNumber);
}
