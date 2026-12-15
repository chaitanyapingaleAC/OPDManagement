package com.opdlive.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TokenBookingRequest {

    @NotNull(message = "Clinic service ID is required")
    private Long serviceId;

    private LocalDate visitDate;
}
