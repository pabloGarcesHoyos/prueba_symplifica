package com.symplifica.dashboard.employee;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.symplifica.dashboard.employee.dto.EmployeeRequest;
import com.symplifica.dashboard.employee.dto.EmployeeResponse;
import com.symplifica.dashboard.employee.exception.EmployeeNotFoundException;
import com.symplifica.dashboard.exception.GlobalExceptionHandler;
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
 * this slice: this suite verifies {@code EmployeeController}'s own logic
 * (mapping, status codes, validation), not authentication/authorization,
 * which has its own dedicated tests ({@code JwtAuthenticationFilterTest},
 * {@code SecurityIntegrationTest}). Without this, every request here would be
 * rejected by Spring Boot's default security auto-configuration (which
 * {@code @WebMvcTest} falls back to, since it doesn't import the real {@code
 * SecurityConfig}) before ever reaching the controller — either with a 401
 * (no mock principal) or, with {@code @WithMockUser}, a 403 from CSRF
 * protection on POST, which the real {@code SecurityConfig} disables but this
 * fallback config doesn't.
 */
@WebMvcTest(EmployeeController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmployeeService employeeService;

    @Test
    void findAll_returnsOkWithEmployeeList() throws Exception {
        EmployeeResponse response = new EmployeeResponse(1L, "Ana Gomez", "Bogota", "Backend Engineer",
                "ana@symplifica.com", Instant.now());
        when(employeeService.findAll()).thenReturn(List.of(response));

        mockMvc.perform(get("/api/empleados"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Ana Gomez"));
    }

    @Test
    void findById_existingEmployee_returnsOk() throws Exception {
        EmployeeResponse response = new EmployeeResponse(1L, "Ana Gomez", "Bogota", "Backend Engineer",
                "ana@symplifica.com", Instant.now());
        when(employeeService.findById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/empleados/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.city").value("Bogota"));
    }

    @Test
    void findById_unknownEmployee_returnsNotFound() throws Exception {
        when(employeeService.findById(eq(404L))).thenThrow(new EmployeeNotFoundException(404L));

        mockMvc.perform(get("/api/empleados/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void create_validRequest_returnsCreatedWithLocationHeader() throws Exception {
        EmployeeRequest request = new EmployeeRequest("Ana Gomez", "Bogota", "Backend Engineer", "ana@symplifica.com");
        EmployeeResponse response = new EmployeeResponse(1L, "Ana Gomez", "Bogota", "Backend Engineer",
                "ana@symplifica.com", Instant.now());
        when(employeeService.create(any(EmployeeRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/empleados")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/empleados/1"))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void create_blankNameAndInvalidEmail_returnsBadRequestWithFieldErrors() throws Exception {
        EmployeeRequest invalidRequest = new EmployeeRequest("", "Bogota", null, "not-an-email");

        mockMvc.perform(post("/api/empleados")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void create_absurdlyLongName_returnsBadRequestWithSizeValidationMessage() throws Exception {
        String hugeName = "A".repeat(5000);
        EmployeeRequest invalidRequest = new EmployeeRequest(hugeName, "Bogota", null, "ana@symplifica.com");

        mockMvc.perform(post("/api/empleados")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void create_nameWithDigits_returnsBadRequest() throws Exception {
        EmployeeRequest invalidRequest = new EmployeeRequest("Ana2", "Bogota", null, "ana@symplifica.com");

        mockMvc.perform(post("/api/empleados")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void update_validRequest_returnsOk() throws Exception {
        EmployeeRequest request = new EmployeeRequest("Ana Gómez Ruiz", "Medellin", "Tech Lead", "ana.ruiz@symplifica.com");
        EmployeeResponse response = new EmployeeResponse(1L, "Ana Gómez Ruiz", "Medellin", "Tech Lead",
                "ana.ruiz@symplifica.com", Instant.now());
        when(employeeService.update(eq(1L), any(EmployeeRequest.class))).thenReturn(response);

        mockMvc.perform(put("/api/empleados/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Medellin"));
    }

    @Test
    void update_unknownEmployee_returnsNotFound() throws Exception {
        EmployeeRequest request = new EmployeeRequest("Ana Gomez", "Bogota", "Backend Engineer", "ana@symplifica.com");
        when(employeeService.update(eq(404L), any(EmployeeRequest.class))).thenThrow(new EmployeeNotFoundException(404L));

        mockMvc.perform(put("/api/empleados/404")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_invalidRequest_returnsBadRequest() throws Exception {
        EmployeeRequest invalidRequest = new EmployeeRequest("", "Bogota", null, "not-an-email");

        mockMvc.perform(put("/api/empleados/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void delete_existingEmployee_returnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/empleados/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void delete_unknownEmployee_returnsNotFound() throws Exception {
        doThrow(new EmployeeNotFoundException(404L)).when(employeeService).delete(404L);

        mockMvc.perform(delete("/api/empleados/404"))
                .andExpect(status().isNotFound());
    }

    /**
     * Regression guard: adding a catch-all {@code @ExceptionHandler(Exception.class)}
     * (see GlobalExceptionHandler) would otherwise shadow Spring's own default
     * 400 handling for a path variable that fails to convert to its declared
     * type, turning a routine client error into a misleading 500.
     */
    @Test
    void findById_nonNumericId_returnsBadRequestNotServerError() throws Exception {
        mockMvc.perform(get("/api/empleados/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    /**
     * Same regression guard as above, for malformed JSON bodies.
     */
    @Test
    void create_malformedJsonBody_returnsBadRequestNotServerError() throws Exception {
        mockMvc.perform(post("/api/empleados")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Ana\", \"city\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
