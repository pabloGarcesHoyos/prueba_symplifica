package com.symplifica.dashboard.benefit.dto;

import com.symplifica.dashboard.benefit.Benefit;
import java.math.BigDecimal;
import java.time.Instant;

public record BenefitResponse(
        Long id,
        Long employeeId,
        String benefitName,
        BigDecimal amount,
        Instant createdAt) {

    public static BenefitResponse from(Benefit benefit) {
        return new BenefitResponse(
                benefit.getId(),
                benefit.getEmployee().getId(),
                benefit.getBenefitName(),
                benefit.getAmount(),
                benefit.getCreatedAt());
    }
}
