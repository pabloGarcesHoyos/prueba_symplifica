package com.symplifica.dashboard.benefit;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BenefitRepository extends JpaRepository<Benefit, Long> {

    List<Benefit> findByEmployeeId(Long employeeId);

    void deleteByEmployeeId(Long employeeId);
}
