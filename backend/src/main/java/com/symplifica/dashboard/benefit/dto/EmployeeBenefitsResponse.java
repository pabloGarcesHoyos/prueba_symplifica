package com.symplifica.dashboard.benefit.dto;

import com.symplifica.dashboard.employee.dto.EmployeeResponse;
import com.symplifica.dashboard.geolocation.GeolocationCoordinates;
import java.util.List;

/**
 * Groups an employee's basic data, their benefits, and their city's
 * coordinates. {@code coordinates} is {@code null} when the geolocation
 * provider could not resolve the employee's city — see
 * {@code BenefitServiceImpl.findBenefitsByEmployee} for why that failure does
 * not fail this endpoint.
 */
public record EmployeeBenefitsResponse(
        EmployeeResponse employee,
        List<BenefitResponse> benefits,
        GeolocationCoordinates coordinates) {
}
