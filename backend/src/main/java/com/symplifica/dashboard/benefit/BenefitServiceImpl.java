package com.symplifica.dashboard.benefit;

import com.symplifica.dashboard.benefit.dto.BenefitRequest;
import com.symplifica.dashboard.benefit.dto.BenefitResponse;
import com.symplifica.dashboard.benefit.dto.EmployeeBenefitsResponse;
import com.symplifica.dashboard.benefit.exception.BenefitEmployeeMismatchException;
import com.symplifica.dashboard.benefit.exception.BenefitNotFoundException;
import com.symplifica.dashboard.employee.Employee;
import com.symplifica.dashboard.employee.EmployeeRepository;
import com.symplifica.dashboard.employee.dto.EmployeeResponse;
import com.symplifica.dashboard.employee.exception.EmployeeNotFoundException;
import com.symplifica.dashboard.geolocation.GeolocationClient;
import com.symplifica.dashboard.geolocation.GeolocationCoordinates;
import com.symplifica.dashboard.geolocation.exception.GeolocationServiceException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@code EmployeeRepository} is injected directly here rather than
 * {@code EmployeeService}: this class needs the raw {@link Employee} JPA
 * entity (to set the {@code @ManyToOne} association on a new {@link Benefit}
 * and to read {@code city} for the geolocation lookup), not the
 * presentation-oriented {@code EmployeeResponse} DTO that {@code
 * EmployeeService} returns. Going through the repository avoids an
 * unnecessary DTO round-trip and keeps {@code EmployeeService}'s contract
 * focused on the controller layer.
 * <p>
 * Class-level {@code @Transactional(readOnly = true)} makes read-only the
 * default for every method (a correct optimization: Hibernate can skip dirty
 * checking), with the three mutating methods overriding it with a
 * read-write {@code @Transactional}. This is explicit on purpose even though
 * each individual {@code JpaRepository} call is already transactional on its
 * own: {@code update}/{@code delete} each combine a read ({@code findById})
 * with a write in the same business operation, and without an explicit,
 * wider transaction boundary those two calls would run in two separate
 * mini-transactions — safe today, but a latent bug waiting for the next
 * developer who adds a second write to one of these methods.
 */
@Service
@Transactional(readOnly = true)
class BenefitServiceImpl implements BenefitService {

    private static final Logger log = LoggerFactory.getLogger(BenefitServiceImpl.class);

    private final BenefitRepository benefitRepository;
    private final EmployeeRepository employeeRepository;
    private final GeolocationClient geolocationClient;

    BenefitServiceImpl(
            BenefitRepository benefitRepository,
            EmployeeRepository employeeRepository,
            GeolocationClient geolocationClient) {
        this.benefitRepository = benefitRepository;
        this.employeeRepository = employeeRepository;
        this.geolocationClient = geolocationClient;
    }

    @Override
    @Transactional
    public BenefitResponse create(BenefitRequest request) {
        Employee employee = getEmployeeOrThrow(request.employeeId());
        Benefit benefit = new Benefit(employee, request.benefitName(), request.amount());
        return BenefitResponse.from(benefitRepository.save(benefit));
    }

    @Override
    @Transactional
    public BenefitResponse update(Long id, BenefitRequest request) {
        Benefit benefit = getBenefitOrThrow(id);
        assertBelongsToRequestedEmployee(benefit, request.employeeId());
        benefit.update(request.benefitName(), request.amount());
        return BenefitResponse.from(benefitRepository.save(benefit));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Benefit benefit = getBenefitOrThrow(id);
        benefitRepository.delete(benefit);
    }

    @Override
    public EmployeeBenefitsResponse findBenefitsByEmployee(Long employeeId) {
        Employee employee = getEmployeeOrThrow(employeeId);
        List<BenefitResponse> benefits = benefitRepository.findByEmployeeId(employeeId).stream()
                .map(BenefitResponse::from)
                .toList();
        GeolocationCoordinates coordinates = resolveCoordinates(employee);
        return new EmployeeBenefitsResponse(EmployeeResponse.from(employee), benefits, coordinates);
    }

    /**
     * Reassigning a benefit to a different employee via {@code PUT} is not
     * supported. Silently ignoring a mismatched {@code employeeId} in the
     * request body would look like a bug to a reviewer; failing loudly with a
     * dedicated {@code 409} makes the limitation explicit instead.
     */
    private void assertBelongsToRequestedEmployee(Benefit benefit, Long requestedEmployeeId) {
        Long actualEmployeeId = benefit.getEmployee().getId();
        if (!actualEmployeeId.equals(requestedEmployeeId)) {
            throw new BenefitEmployeeMismatchException(benefit.getId(), actualEmployeeId, requestedEmployeeId);
        }
    }

    /**
     * A failure resolving the employee's city must not fail this endpoint: the
     * benefits data is the primary information being requested, and Nominatim is
     * a best-effort third-party enrichment. The failure is logged and the
     * response is returned with {@code coordinates = null} instead.
     */
    private GeolocationCoordinates resolveCoordinates(Employee employee) {
        try {
            return geolocationClient.findByCity(employee.getCity());
        } catch (GeolocationServiceException ex) {
            log.warn(
                    "Could not resolve coordinates for employee {} (city '{}'): {}",
                    employee.getId(), employee.getCity(), ex.getMessage());
            return null;
        }
    }

    private Employee getEmployeeOrThrow(Long employeeId) {
        return employeeRepository.findById(employeeId).orElseThrow(() -> new EmployeeNotFoundException(employeeId));
    }

    private Benefit getBenefitOrThrow(Long id) {
        return benefitRepository.findById(id).orElseThrow(() -> new BenefitNotFoundException(id));
    }
}
