package com.opdlive.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStats {

    private long totalPatients;
    private long totalServices;
    private long activeServices;
    private long todayTokens;
    private long waitingTokens;
    private long calledTokens;
    private long completedTokens;
    private long cancelledTokens;
}
