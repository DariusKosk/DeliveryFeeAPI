package com.kosk.fujitsu.delivery;

import com.kosk.fujitsu.exceptions.ForbiddenVehicleException;
import com.kosk.fujitsu.exceptions.UnsupportedCityException;
import com.kosk.fujitsu.exceptions.UnsupportedVehicleTypeException;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DeliveryFeeControllerTest {

    private MockMvc mockMvc;

    private DeliveryFeeService feeService;

    @BeforeEach
    void setUp() {
        feeService = Mockito.mock(DeliveryFeeService.class);
        DeliveryFeeController controller = new DeliveryFeeController(feeService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void getFeeSuccess() throws Exception {
        DeliveryFeeResponse resp = new DeliveryFeeResponse(3.0, 0.0, 0.0, 0.0, 3.0, "EUR", "ok");
        when(feeService.calculateFee("Tallinn", "Bike", null)).thenReturn(resp);

        mockMvc.perform(get("/api/delivery-fee").param("city", "Tallinn").param("vehicleType", "Bike"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseFee").value(3.0))
                .andExpect(jsonPath("$.currency").value("EUR"))
                .andExpect(jsonPath("$.message").value("ok"));
    }

    @Test
    void invalidDatetimeFormat() throws Exception {
        mockMvc.perform(get("/api/delivery-fee").param("city", "Tallinn").param("vehicleType", "Bike").param("datetime", "not-a-datetime"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(Matchers.containsString("Invalid datetime format")));
    }

    @Test
    void historicalDatetimeParsedAndPassedToService() throws Exception {
        DeliveryFeeResponse resp = new DeliveryFeeResponse(3.0, 0.0, 0.0, 0.0, 3.0, "EUR", "historical");
        when(feeService.calculateFee(eq("Tallinn"), eq("Bike"), any(LocalDateTime.class))).thenReturn(resp);

        mockMvc.perform(get("/api/delivery-fee").param("city", "Tallinn").param("vehicleType", "Bike").param("datetime", "2026-03-30T15:45:38Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("historical"));

        ArgumentCaptor<LocalDateTime> captor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(feeService).calculateFee(eq("Tallinn"), eq("Bike"), captor.capture());
        assertEquals(LocalDateTime.of(2026, 3, 30, 15, 45, 38), captor.getValue());
    }

    @Test
    void unsupportedCityReturnsBadRequest() throws Exception {
        when(feeService.calculateFee("Unknown", "Bike", null)).thenThrow(new UnsupportedCityException("Unsupported city: Unknown"));

        mockMvc.perform(get("/api/delivery-fee").param("city", "Unknown").param("vehicleType", "Bike"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value(Matchers.containsString("Unknown")));
    }

    @Test
    void forbiddenVehicleReturnsBadRequest() throws Exception {
        when(feeService.calculateFee("Tartu", "Bike", null)).thenThrow(new ForbiddenVehicleException("forbidden"));

        mockMvc.perform(get("/api/delivery-fee").param("city", "Tartu").param("vehicleType", "Bike"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("forbidden"));
    }

    @Test
    void runtimeExceptionReturnsInternalServerError() throws Exception {
        when(feeService.calculateFee(anyString(), anyString(), any())).thenThrow(new RuntimeException("boom"));

        mockMvc.perform(get("/api/delivery-fee").param("city", "Tallinn").param("vehicleType", "Car"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("Internal error"));
    }

}
