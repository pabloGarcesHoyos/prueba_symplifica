package com.symplifica.dashboard.auth.dto;

import com.symplifica.dashboard.auth.Role;
import com.symplifica.dashboard.validation.ValidationPatterns;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * {@code role} is required explicitly rather than assumed/defaulted to
 * {@code ADMIN}, even though it's the only value that exists today — the
 * endpoint is ready for a second role to be added later without an implicit
 * "everyone is admin" assumption baked into the request shape.
 */
public record CreateUserRequest(
        @NotBlank @Pattern(
                regexp = ValidationPatterns.USERNAME,
                message = "3-50 caracteres, solo letras, números, puntos, guiones y guiones bajos, sin espacios")
        String username,
        @NotBlank @Pattern(
                regexp = ValidationPatterns.PASSWORD_COMPLEXITY,
                message = "Mínimo 8 caracteres, con al menos una letra y un número")
        String password,
        @NotNull Role role) {

    public CreateUserRequest {
        username = username == null ? null : username.trim();
    }
}
