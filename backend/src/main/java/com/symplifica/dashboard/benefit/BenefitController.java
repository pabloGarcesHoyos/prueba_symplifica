package com.symplifica.dashboard.benefit;

import com.symplifica.dashboard.benefit.dto.BenefitRequest;
import com.symplifica.dashboard.benefit.dto.BenefitResponse;
import com.symplifica.dashboard.benefit.dto.EmployeeBenefitsResponse;
import com.symplifica.dashboard.employee.EmployeeController;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Also exposes {@code GET /api/empleados/{id}/beneficios}: kept here rather
 * than in {@code EmployeeController} because the endpoint's core logic
 * (fetching benefits + resolving geolocation) belongs to {@link BenefitService}.
 * Two distinct resource paths are served from this controller, so a
 * class-level {@code @RequestMapping} (as in {@code EmployeeController})
 * doesn't fit; the paths are kept as named constants instead of repeated
 * string literals.
 */
@RestController
public class BenefitController {

    private static final String BENEFITS_PATH = "/api/beneficios";
    private static final String EMPLOYEE_BENEFITS_PATH = EmployeeController.EMPLOYEES_PATH + "/{id}/beneficios";

    private final BenefitService benefitService;

    public BenefitController(BenefitService benefitService) {
        this.benefitService = benefitService;
    }

    @PostMapping(BENEFITS_PATH)
    public ResponseEntity<BenefitResponse> create(@Valid @RequestBody BenefitRequest request) {
        BenefitResponse created = benefitService.create(request);
        return ResponseEntity.created(URI.create(BENEFITS_PATH + "/" + created.id())).body(created);
    }

    @PutMapping(BENEFITS_PATH + "/{id}")
    public ResponseEntity<BenefitResponse> update(@PathVariable Long id, @Valid @RequestBody BenefitRequest request) {
        return ResponseEntity.ok(benefitService.update(id, request));
    }

    @DeleteMapping(BENEFITS_PATH + "/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        benefitService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(EMPLOYEE_BENEFITS_PATH)
    public ResponseEntity<EmployeeBenefitsResponse> findBenefitsByEmployee(@PathVariable Long id) {
        return ResponseEntity.ok(benefitService.findBenefitsByEmployee(id));
    }
}
