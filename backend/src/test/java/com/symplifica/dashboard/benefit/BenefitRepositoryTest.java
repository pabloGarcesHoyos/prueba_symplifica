package com.symplifica.dashboard.benefit;

import static org.assertj.core.api.Assertions.assertThat;

import com.symplifica.dashboard.employee.Employee;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

/**
 * Runs against the in-memory H2 database (see src/test/resources/application.yml),
 * not a real PostgreSQL instance.
 */
@DataJpaTest
class BenefitRepositoryTest {

    @Autowired
    private BenefitRepository benefitRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void findByEmployeeId_returnsOnlyBenefitsForThatEmployee() {
        Employee employeeOne = persist(new Employee("Ana Gomez", "Bogota", "Backend Engineer", "ana@symplifica.com"));
        Employee employeeTwo = persist(new Employee("Carlos Ruiz", "Medellin", "HR Analyst", "carlos@symplifica.com"));
        persist(new Benefit(employeeOne, "Seguro de vida", BigDecimal.valueOf(150000)));
        persist(new Benefit(employeeOne, "Bono de alimentación", BigDecimal.valueOf(80000)));
        persist(new Benefit(employeeTwo, "Seguro de vida", BigDecimal.valueOf(150000)));
        entityManager.flush();

        var employeeOneBenefits = benefitRepository.findByEmployeeId(employeeOne.getId());

        assertThat(employeeOneBenefits).hasSize(2);
        assertThat(employeeOneBenefits)
                .extracting(Benefit::getBenefitName)
                .containsExactlyInAnyOrder("Seguro de vida", "Bono de alimentación");
    }

    @Test
    void findByEmployeeId_employeeWithNoBenefits_returnsEmptyList() {
        Employee employee = persist(new Employee("Ana Gomez", "Bogota", "Backend Engineer", "ana@symplifica.com"));
        entityManager.flush();

        assertThat(benefitRepository.findByEmployeeId(employee.getId())).isEmpty();
    }

    private <T> T persist(T entity) {
        entityManager.persist(entity);
        return entity;
    }
}
