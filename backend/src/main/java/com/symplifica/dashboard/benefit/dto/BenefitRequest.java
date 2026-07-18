package com.symplifica.dashboard.benefit.dto;

import com.symplifica.dashboard.validation.ValidationPatterns;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * {@code amount} is always a whole number of COP — no cents. Colombian pesos
 * haven't had circulating sub-unit coins in practice for years, and the
 * frontend already formats currency with zero fraction digits
 * (`Intl.NumberFormat('es-CO', { maximumFractionDigits: 0 })`); enforcing it
 * here too (via {@code @Digits(fraction = 0)}) keeps both layers consistent.
 */
public record BenefitRequest(
        @NotNull Long employeeId,
        @NotBlank @Size(max = 255) @Pattern(
                regexp = ValidationPatterns.NAME_WITH_NUMBERS,
                message = "Solo puede contener letras, números, espacios y guiones")
        String benefitName,
        @NotNull @Positive @Digits(integer = 15, fraction = 0) BigDecimal amount) {

    /** Trims before validation runs — never persist a stray-whitespace name. */
    public BenefitRequest {
        benefitName = benefitName == null ? null : benefitName.trim();
    }
}
