package com.symplifica.dashboard.benefit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.symplifica.dashboard.benefit.dto.BenefitRequest;
import com.symplifica.dashboard.benefit.dto.BenefitResponse;
import com.symplifica.dashboard.benefit.dto.EmployeeBenefitsResponse;
import com.symplifica.dashboard.benefit.exception.BenefitEmployeeMismatchException;
import com.symplifica.dashboard.benefit.exception.BenefitNotFoundException;
import com.symplifica.dashboard.employee.Employee;
import com.symplifica.dashboard.employee.EmployeeRepository;
import com.symplifica.dashboard.employee.exception.EmployeeNotFoundException;
import com.symplifica.dashboard.geolocation.GeolocationClient;
import com.symplifica.dashboard.geolocation.GeolocationCoordinates;
import com.symplifica.dashboard.geolocation.exception.GeolocationServiceException;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link BenefitRepository}, {@link EmployeeRepository} and
 * {@link GeolocationClient} are all mocked with Mockito — no real database and
 * no real network call is involved in this test suite.
 */
@ExtendWith(MockitoExtension.class)
class BenefitServiceImplTest {

    @Mock
    private BenefitRepository benefitRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private GeolocationClient geolocationClient;

    private BenefitService benefitService;

    @BeforeEach
    void setUp() {
        benefitService = new BenefitServiceImpl(benefitRepository, employeeRepository, geolocationClient);
    }

    @Test
    void create_existingEmployee_persistsBenefit() {
        Employee employee = employeeWithId(1L, "Ana Gomez", "Bogota");
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        BenefitRequest request = new BenefitRequest(1L, "Seguro de vida", BigDecimal.valueOf(150000));
        Benefit saved = benefitWithId(1L, employee, "Seguro de vida", BigDecimal.valueOf(150000));
        when(benefitRepository.save(any(Benefit.class))).thenReturn(saved);

        BenefitResponse response = benefitService.create(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.employeeId()).isEqualTo(1L);
        assertThat(response.benefitName()).isEqualTo("Seguro de vida");
        assertThat(response.amount()).isEqualByComparingTo("150000");
    }

    @Test
    void create_unknownEmployee_throwsEmployeeNotFoundException() {
        when(employeeRepository.findById(404L)).thenReturn(Optional.empty());
        BenefitRequest request = new BenefitRequest(404L, "Seguro de vida", BigDecimal.TEN);

        assertThatThrownBy(() -> benefitService.create(request))
                .isInstanceOf(EmployeeNotFoundException.class)
                .hasMessageContaining("404");
    }

    @Test
    void update_matchingEmployeeId_reflectsChanges() {
        Employee employee = employeeWithId(1L, "Ana Gomez", "Bogota");
        Benefit existing = benefitWithId(7L, employee, "Seguro de vida", BigDecimal.valueOf(100000));
        when(benefitRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(benefitRepository.save(any(Benefit.class))).thenAnswer(invocation -> invocation.getArgument(0));
        BenefitRequest request = new BenefitRequest(1L, "Seguro dental", BigDecimal.valueOf(200000));

        BenefitResponse response = benefitService.update(7L, request);

        assertThat(response.benefitName()).isEqualTo("Seguro dental");
        assertThat(response.amount()).isEqualByComparingTo("200000");
    }

    @Test
    void update_unknownBenefit_throwsBenefitNotFoundException() {
        when(benefitRepository.findById(999L)).thenReturn(Optional.empty());
        BenefitRequest request = new BenefitRequest(1L, "Seguro dental", BigDecimal.valueOf(200000));

        assertThatThrownBy(() -> benefitService.update(999L, request))
                .isInstanceOf(BenefitNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    void update_mismatchedEmployeeId_throwsBenefitEmployeeMismatchExceptionAndDoesNotSave() {
        Employee actualOwner = employeeWithId(1L, "Ana Gomez", "Bogota");
        Benefit existing = benefitWithId(7L, actualOwner, "Seguro de vida", BigDecimal.valueOf(100000));
        when(benefitRepository.findById(7L)).thenReturn(Optional.of(existing));
        BenefitRequest request = new BenefitRequest(2L, "Seguro dental", BigDecimal.valueOf(200000));

        assertThatThrownBy(() -> benefitService.update(7L, request))
                .isInstanceOf(BenefitEmployeeMismatchException.class)
                .hasMessageContaining("7")
                .hasMessageContaining("1")
                .hasMessageContaining("2");
        verify(benefitRepository, never()).save(any(Benefit.class));
    }

    @Test
    void delete_existingBenefit_removesIt() {
        Employee employee = employeeWithId(1L, "Ana Gomez", "Bogota");
        Benefit existing = benefitWithId(7L, employee, "Seguro de vida", BigDecimal.valueOf(100000));
        when(benefitRepository.findById(7L)).thenReturn(Optional.of(existing));

        benefitService.delete(7L);

        verify(benefitRepository).delete(existing);
    }

    @Test
    void delete_unknownBenefit_throwsBenefitNotFoundExceptionAndDoesNotCallDelete() {
        when(benefitRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> benefitService.delete(999L))
                .isInstanceOf(BenefitNotFoundException.class)
                .hasMessageContaining("999");
        verify(benefitRepository, never()).delete(any(Benefit.class));
    }

    @Test
    void findBenefitsByEmployee_happyPath_includesResolvedCoordinates() {
        Employee employee = employeeWithId(1L, "Ana Gomez", "Bogota");
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        Benefit benefit = benefitWithId(1L, employee, "Seguro de vida", BigDecimal.valueOf(150000));
        when(benefitRepository.findByEmployeeId(1L)).thenReturn(List.of(benefit));
        GeolocationCoordinates coordinates = new GeolocationCoordinates(4.65, -74.08, "Bogota, Colombia");
        when(geolocationClient.findByCity("Bogota")).thenReturn(coordinates);

        EmployeeBenefitsResponse response = benefitService.findBenefitsByEmployee(1L);

        assertThat(response.employee().id()).isEqualTo(1L);
        assertThat(response.benefits()).hasSize(1);
        assertThat(response.coordinates()).isEqualTo(coordinates);
    }

    @Test
    void findBenefitsByEmployee_unknownEmployee_throwsEmployeeNotFoundException() {
        when(employeeRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> benefitService.findBenefitsByEmployee(404L))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    @Test
    void findBenefitsByEmployee_geolocationFails_returnsBenefitsWithNullCoordinates() {
        Employee employee = employeeWithId(1L, "Ana Gomez", "CiudadInexistenteXYZ");
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        Benefit benefit = benefitWithId(1L, employee, "Seguro de vida", BigDecimal.valueOf(150000));
        when(benefitRepository.findByEmployeeId(1L)).thenReturn(List.of(benefit));
        when(geolocationClient.findByCity("CiudadInexistenteXYZ"))
                .thenThrow(new GeolocationServiceException("No se encontraron coordenadas"));

        EmployeeBenefitsResponse response = benefitService.findBenefitsByEmployee(1L);

        assertThat(response.benefits()).hasSize(1);
        assertThat(response.coordinates()).isNull();
    }

    private Employee employeeWithId(Long id, String name, String city) {
        Employee employee = new Employee(name, city, "Analyst", name.toLowerCase().replace(" ", ".") + "@symplifica.com");
        setField(employee, Employee.class, "id", id);
        return employee;
    }

    private Benefit benefitWithId(Long id, Employee employee, String benefitName, BigDecimal amount) {
        Benefit benefit = new Benefit(employee, benefitName, amount);
        setField(benefit, Benefit.class, "id", id);
        return benefit;
    }

    private void setField(Object target, Class<?> declaringClass, String fieldName, Object value) {
        try {
            Field field = declaringClass.getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
