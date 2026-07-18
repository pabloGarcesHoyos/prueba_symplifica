package com.symplifica.dashboard.benefit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.symplifica.dashboard.benefit.dto.BenefitRequest;
import com.symplifica.dashboard.benefit.dto.BenefitResponse;
import com.symplifica.dashboard.benefit.dto.EmployeeBenefitsResponse;
import com.symplifica.dashboard.benefit.exception.BenefitEmployeeMismatchException;
import com.symplifica.dashboard.benefit.exception.BenefitNotFoundException;
import com.symplifica.dashboard.employee.dto.EmployeeResponse;
import com.symplifica.dashboard.exception.GlobalExceptionHandler;
import com.symplifica.dashboard.geolocation.GeolocationCoordinates;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * {@code addFilters = false} disables the Spring Security filter chain for
 * this slice — see the equivalent note on {@code EmployeeControllerTest} for
 * the full reasoning: this suite verifies {@code BenefitController}'s own
 * logic, not authentication/authorization.
 */
@WebMvcTest(BenefitController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class BenefitControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private BenefitService benefitService;

    @Test
    void create_validRequest_returnsCreatedWithLocationHeader() throws Exception {
        BenefitRequest request = new BenefitRequest(1L, "Seguro de vida", BigDecimal.valueOf(150000));
        BenefitResponse response = new BenefitResponse(1L, 1L, "Seguro de vida", BigDecimal.valueOf(150000), Instant.now());
        when(benefitService.create(any(BenefitRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/beneficios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/beneficios/1"))
                .andExpect(jsonPath("$.benefitName").value("Seguro de vida"));
    }

    @Test
    void create_unexpectedException_returnsGenericServerErrorWithoutLeakingDetails() throws Exception {
        BenefitRequest request = new BenefitRequest(1L, "Seguro de vida", BigDecimal.valueOf(150000));
        when(benefitService.create(any(BenefitRequest.class)))
                .thenThrow(new IllegalStateException("db password is hunter2; connection string leaked here"));

        mockMvc.perform(post("/api/beneficios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Ha ocurrido un error interno"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("hunter2"))));
    }

    @Test
    void create_negativeAmount_returnsBadRequestWithValidationMessage() throws Exception {
        BenefitRequest invalidRequest = new BenefitRequest(1L, "Seguro de vida", BigDecimal.valueOf(-100));

        mockMvc.perform(post("/api/beneficios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").exists());
    }

    @Test
    void update_existingBenefit_returnsOk() throws Exception {
        BenefitRequest request = new BenefitRequest(1L, "Seguro dental", BigDecimal.valueOf(200000));
        BenefitResponse response = new BenefitResponse(7L, 1L, "Seguro dental", BigDecimal.valueOf(200000), Instant.now());
        when(benefitService.update(eq(7L), any(BenefitRequest.class))).thenReturn(response);

        mockMvc.perform(put("/api/beneficios/7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.benefitName").value("Seguro dental"));
    }

    @Test
    void update_unknownBenefit_returnsNotFound() throws Exception {
        BenefitRequest request = new BenefitRequest(1L, "Seguro dental", BigDecimal.valueOf(200000));
        when(benefitService.update(eq(999L), any(BenefitRequest.class))).thenThrow(new BenefitNotFoundException(999L));

        mockMvc.perform(put("/api/beneficios/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_mismatchedEmployeeId_returnsConflict() throws Exception {
        BenefitRequest request = new BenefitRequest(2L, "Seguro dental", BigDecimal.valueOf(200000));
        when(benefitService.update(eq(7L), any(BenefitRequest.class)))
                .thenThrow(new BenefitEmployeeMismatchException(7L, 1L, 2L));

        mockMvc.perform(put("/api/beneficios/7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        "El beneficio 7 pertenece al empleado 1, no a 2. Reasignar beneficios entre empleados no está soportado."));
    }

    @Test
    void delete_existingBenefit_returnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/beneficios/7"))
                .andExpect(status().isNoContent());
    }

    @Test
    void findBenefitsByEmployee_returnsOkWithBenefitsAndCoordinates() throws Exception {
        EmployeeResponse employee = new EmployeeResponse(1L, "Ana Gomez", "Bogota", "Backend Engineer",
                "ana@symplifica.com", Instant.now());
        BenefitResponse benefit = new BenefitResponse(1L, 1L, "Seguro de vida", BigDecimal.valueOf(150000), Instant.now());
        GeolocationCoordinates coordinates = new GeolocationCoordinates(4.65, -74.08, "Bogota, Colombia");
        EmployeeBenefitsResponse response = new EmployeeBenefitsResponse(employee, List.of(benefit), coordinates);
        when(benefitService.findBenefitsByEmployee(1L)).thenReturn(response);

        mockMvc.perform(get("/api/empleados/1/beneficios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employee.id").value(1))
                .andExpect(jsonPath("$.benefits[0].benefitName").value("Seguro de vida"))
                .andExpect(jsonPath("$.coordinates.latitude").value(4.65));
    }
}
