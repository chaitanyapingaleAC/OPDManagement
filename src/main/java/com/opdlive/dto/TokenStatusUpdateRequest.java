package com.opdlive.dto;

import com.opdlive.enums.TokenStatus;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TokenStatusUpdateRequest {

    @NotNull(message = "Token status is required")
    private TokenStatus status;
}
