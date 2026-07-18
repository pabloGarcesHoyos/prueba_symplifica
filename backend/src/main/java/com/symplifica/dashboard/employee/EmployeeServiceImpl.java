package com.symplifica.dashboard.employee;

import com.symplifica.dashboard.benefit.BenefitRepository;
import com.symplifica.dashboard.employee.dto.EmployeeRequest;
import com.symplifica.dashboard.employee.dto.EmployeeResponse;
import com.symplifica.dashboard.employee.exception.EmployeeNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Class-level {@code @Transactional(readOnly = true)} makes read-only the
 * default; {@code create}/{@code update}/{@code delete} override it with a
 * read-write {@code @Transactional} — {@code update}/{@code delete} each
 * combine a {@code findById} with a write in the same business operation
 * (same reasoning as {@code BenefitServiceImpl}).
 * <p>
 * Changing an employee's {@code city} via {@code update} requires no extra
 * handling: coordinates are never persisted (see {@code BenefitServiceImpl}),
 * so the next call to {@code GET /api/empleados/{id}/beneficios} simply
 * resolves the new city against Nominatim like any other lookup.
 * <p>
 * {@code delete} removes the employee's benefits first: {@code benefits.employee_id}
 * has no {@code ON DELETE CASCADE} at the DB level, so deleting an employee
 * with benefits still attached would otherwise fail the FK constraint —
 * found by actually exercising the delete-with-benefits path end to end,
 * not just unit-testing it in isolation. This matches what the delete
 * confirmation dialog already promises the user ("also deletes N associated
 * benefits").
 */
@Service
@Transactional(readOnly = true)
class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final BenefitRepository benefitRepository;

    EmployeeServiceImpl(EmployeeRepository employeeRepository, BenefitRepository benefitRepository) {
        this.employeeRepository = employeeRepository;
        this.benefitRepository = benefitRepository;
    }

    @Override
    public List<EmployeeResponse> findAll() {
        return employeeRepository.findAll().stream()
                .map(EmployeeResponse::from)
                .toList();
    }

    @Override
    public EmployeeResponse findById(Long id) {
        return EmployeeResponse.from(getEmployeeOrThrow(id));
    }

    @Override
    @Transactional
    public EmployeeResponse create(EmployeeRequest request) {
        Employee employee = new Employee(request.name(), request.city(), request.position(), request.email());
        return EmployeeResponse.from(employeeRepository.save(employee));
    }

    @Override
    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = getEmployeeOrThrow(id);
        employee.update(request.name(), request.city(), request.position(), request.email());
        return EmployeeResponse.from(employeeRepository.save(employee));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Employee employee = getEmployeeOrThrow(id);
        benefitRepository.deleteByEmployeeId(id);
        employeeRepository.delete(employee);
    }

    private Employee getEmployeeOrThrow(Long id) {
        return employeeRepository.findById(id).orElseThrow(() -> new EmployeeNotFoundException(id));
    }
}
