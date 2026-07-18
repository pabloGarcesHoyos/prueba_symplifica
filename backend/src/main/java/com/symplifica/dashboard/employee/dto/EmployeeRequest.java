package com.symplifica.dashboard.employee.dto;

import com.symplifica.dashboard.validation.ValidationPatterns;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EmployeeRequest(
        @NotBlank @Size(max = 255) @Pattern(
                regexp = ValidationPatterns.PERSON_NAME,
                message = "Solo puede contener letras, espacios y guiones")
        String name,
        @NotBlank @Size(max = 255) String city,
        @Size(max = 255) String position,
        @NotBlank @Email @Size(max = 255) String email) {

    /** Trims every text field before validation runs — never persist stray whitespace. */
    public EmployeeRequest {
        name = trim(name);
        city = trim(city);
        position = blankToNull(trim(position));
        email = trim(email);
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value;
    }
}
