package com.symplifica.dashboard.geolocation;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.symplifica.dashboard.exception.GlobalExceptionHandler;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(GeolocationController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class GeolocationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GeolocationClient geolocationClient;

    @Test
    void suggestCities_returnsOkWithSuggestions() throws Exception {
        List<CitySuggestion> suggestions = List.of(
                new CitySuggestion("Bogotá", "Bogotá, Distrito Capital, Colombia", 4.65, -74.08));
        when(geolocationClient.suggestCities("Bog")).thenReturn(suggestions);

        mockMvc.perform(get("/api/geolocation/ciudades/sugerencias").param("query", "Bog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].city").value("Bogotá"));
    }

    @Test
    void suggestCities_noQueryParam_stillReturnsOkWithEmptyDefault() throws Exception {
        when(geolocationClient.suggestCities("")).thenReturn(List.of());

        mockMvc.perform(get("/api/geolocation/ciudades/sugerencias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
