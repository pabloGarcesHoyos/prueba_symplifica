package com.symplifica.dashboard.employee.dto;

import com.symplifica.dashboard.employee.Employee;
import java.time.Instant;

public record EmployeeResponse(
        Long id,
        String name,
        String city,
        String position,
        String email,
        Instant createdAt) {

    public static EmployeeResponse from(Employee employee) {
        return new EmployeeResponse(
                employee.getId(),
                employee.getName(),
                employee.getCity(),
                employee.getPosition(),
                employee.getEmail(),
                employee.getCreatedAt());
    }
}
