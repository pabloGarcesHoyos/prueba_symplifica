package com.symplifica.dashboard.benefit;

import com.symplifica.dashboard.employee.Employee;
import com.symplifica.dashboard.validation.ValidationPatterns;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * {@code @NotBlank}/{@code @Positive}/{@code @Size} are kept here too (not
 * just on the request DTO) so Hibernate's Bean Validation integration
 * re-checks state on flush, regardless of which code path created or updated
 * the entity.
 */
@Entity
@Table(name = "benefits")
public class Benefit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @NotBlank
    @Size(max = 255)
    @Pattern(regexp = ValidationPatterns.NAME_WITH_NUMBERS)
    @Column(name = "benefit_name", nullable = false)
    private String benefitName;

    @Positive
    @Digits(integer = 15, fraction = 0)
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Benefit() {
        // required by JPA
    }

    public Benefit(Employee employee, String benefitName, BigDecimal amount) {
        this.employee = employee;
        this.benefitName = benefitName;
        this.amount = amount;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Employee getEmployee() {
        return employee;
    }

    public String getBenefitName() {
        return benefitName;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void update(String benefitName, BigDecimal amount) {
        this.benefitName = benefitName;
        this.amount = amount;
    }
}
