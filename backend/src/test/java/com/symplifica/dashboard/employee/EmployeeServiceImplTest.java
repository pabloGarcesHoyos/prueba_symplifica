package com.symplifica.dashboard.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.symplifica.dashboard.benefit.BenefitRepository;
import com.symplifica.dashboard.employee.dto.EmployeeRequest;
import com.symplifica.dashboard.employee.dto.EmployeeResponse;
import com.symplifica.dashboard.employee.exception.EmployeeNotFoundException;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link EmployeeRepository}/{@link BenefitRepository} are mocked with
 * Mockito — no real database is used.
 */
@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private BenefitRepository benefitRepository;

    private EmployeeService employeeService;

    @BeforeEach
    void setUp() {
        employeeService = new EmployeeServiceImpl(employeeRepository, benefitRepository);
    }

    @Test
    void create_validRequest_persistsAndMapsToResponse() {
        EmployeeRequest request = new EmployeeRequest("Ana Gomez", "Bogota", "Backend Engineer", "ana@symplifica.com");
        Employee saved = withId(
                new Employee(request.name(), request.city(), request.position(), request.email()), 1L);
        when(employeeRepository.save(any(Employee.class))).thenReturn(saved);

        EmployeeResponse response = employeeService.create(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Ana Gomez");
        assertThat(response.city()).isEqualTo("Bogota");
        assertThat(response.position()).isEqualTo("Backend Engineer");
        assertThat(response.email()).isEqualTo("ana@symplifica.com");
        verify(employeeRepository).save(any(Employee.class));
    }

    @Test
    void findById_unknownId_throwsEmployeeNotFoundException() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.findById(99L))
                .isInstanceOf(EmployeeNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void findById_existingId_returnsMappedResponse() {
        Employee employee = withId(new Employee("Carlos Ruiz", "Medellin", "HR Analyst", "carlos@symplifica.com"), 5L);
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(employee));

        EmployeeResponse response = employeeService.findById(5L);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.city()).isEqualTo("Medellin");
    }

    @Test
    void findAll_noEmployees_returnsEmptyList() {
        when(employeeRepository.findAll()).thenReturn(List.of());

        assertThat(employeeService.findAll()).isEmpty();
    }

    @Test
    void findAll_withEmployees_returnsMappedList() {
        Employee first = withId(new Employee("Ana Gomez", "Bogota", "Backend Engineer", "ana@symplifica.com"), 1L);
        Employee second = withId(new Employee("Carlos Ruiz", "Medellin", "HR Analyst", "carlos@symplifica.com"), 2L);
        when(employeeRepository.findAll()).thenReturn(List.of(first, second));

        List<EmployeeResponse> responses = employeeService.findAll();

        assertThat(responses).hasSize(2);
        assertThat(responses).extracting(EmployeeResponse::id).containsExactly(1L, 2L);
    }

    @Test
    void update_existingEmployee_reflectsChanges() {
        Employee employee = withId(new Employee("Ana Gomez", "Bogota", "Backend Engineer", "ana@symplifica.com"), 1L);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(employeeRepository.save(any(Employee.class))).thenAnswer(invocation -> invocation.getArgument(0));
        EmployeeRequest request = new EmployeeRequest("Ana Gomez Ruiz", "Medellin", "Tech Lead", "ana.ruiz@symplifica.com");

        EmployeeResponse response = employeeService.update(1L, request);

        assertThat(response.name()).isEqualTo("Ana Gomez Ruiz");
        assertThat(response.city()).isEqualTo("Medellin");
        assertThat(response.position()).isEqualTo("Tech Lead");
        assertThat(response.email()).isEqualTo("ana.ruiz@symplifica.com");
    }

    @Test
    void update_unknownId_throwsEmployeeNotFoundException() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());
        EmployeeRequest request = new EmployeeRequest("Ana Gomez", "Bogota", "Backend Engineer", "ana@symplifica.com");

        assertThatThrownBy(() -> employeeService.update(99L, request))
                .isInstanceOf(EmployeeNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void delete_existingEmployee_removesBenefitsFirstThenEmployee() {
        Employee employee = withId(new Employee("Ana Gomez", "Bogota", "Backend Engineer", "ana@symplifica.com"), 1L);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        employeeService.delete(1L);

        // benefits.employee_id has no ON DELETE CASCADE at the DB level, so
        // the FK-owning side must be cleared first or the delete fails.
        verify(benefitRepository).deleteByEmployeeId(1L);
        verify(employeeRepository).delete(employee);
    }

    @Test
    void delete_unknownId_throwsEmployeeNotFoundExceptionAndDoesNotCallDelete() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.delete(99L))
                .isInstanceOf(EmployeeNotFoundException.class)
                .hasMessageContaining("99");
        verify(benefitRepository, never()).deleteByEmployeeId(any());
        verify(employeeRepository, never()).delete(any(Employee.class));
    }

    /**
     * Sets the {@code id}/{@code createdAt} fields normally assigned by JPA
     * ({@code @GeneratedValue}/{@code @PrePersist}), which never run in these
     * repository-mocked unit tests.
     */
    private Employee withId(Employee employee, Long id) {
        setField(employee, "id", id);
        setField(employee, "createdAt", Instant.now());
        return employee;
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            Field field = Employee.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
