package com.symplifica.dashboard.auth.dto;

import com.symplifica.dashboard.validation.ValidationPatterns;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ChangePasswordRequest(
        @NotBlank String currentPassword,
        @NotBlank @Pattern(
                regexp = ValidationPatterns.PASSWORD_COMPLEXITY,
                message = "Mínimo 8 caracteres, con al menos una letra y un número")
        String newPassword,
        @NotBlank String confirmNewPassword) {
}
