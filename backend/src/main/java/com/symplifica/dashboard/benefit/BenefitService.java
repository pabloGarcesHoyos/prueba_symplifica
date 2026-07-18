package com.symplifica.dashboard.benefit;

import com.symplifica.dashboard.benefit.dto.BenefitRequest;
import com.symplifica.dashboard.benefit.dto.BenefitResponse;
import com.symplifica.dashboard.benefit.dto.EmployeeBenefitsResponse;

public interface BenefitService {

    BenefitResponse create(BenefitRequest request);

    BenefitResponse update(Long id, BenefitRequest request);

    void delete(Long id);

    EmployeeBenefitsResponse findBenefitsByEmployee(Long employeeId);
}
