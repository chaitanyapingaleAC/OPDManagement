package com.opdlive.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.opdlive.entity.Token;
import com.opdlive.enums.TokenStatus;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TokenResponse {

    private Long id;
    private Integer tokenNumber;
    private LocalDate visitDate;
    private TokenStatus status;
    private LocalDateTime createdAt;
    private Long patientId;
    private String patientName;
    private String patientEmail;
    private String patientMobile;
    private Long serviceId;
    private String serviceName;

    public static TokenResponse fromEntity(Token token) {
        TokenResponse dto = new TokenResponse();
        dto.setId(token.getId());
        dto.setTokenNumber(token.getTokenNumber());
        dto.setVisitDate(token.getVisitDate());
        dto.setStatus(token.getStatus());
        dto.setCreatedAt(token.getCreatedAt());
        if (token.getPatient() != null) {
            dto.setPatientId(token.getPatient().getId());
            dto.setPatientName(token.getPatient().getName());
            dto.setPatientEmail(token.getPatient().getEmail());
            dto.setPatientMobile(token.getPatient().getMobile());
        }
        if (token.getClinicService() != null) {
            dto.setServiceId(token.getClinicService().getId());
            dto.setServiceName(token.getClinicService().getServiceName());
        }
        return dto;
    }
}
