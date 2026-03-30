package com.kosk.fujitsu.delivery;

import com.kosk.fujitsu.exceptions.ForbiddenVehicleException;
import com.kosk.fujitsu.weather.WeatherObservation;
import com.kosk.fujitsu.weather.WeatherService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeliveryFeeServiceTest {

    @Mock
    private WeatherService weatherService;

    private DeliveryFeeService feeService;

    @BeforeEach
    void setUp() {
        feeService = new DeliveryFeeService(weatherService);
    }

    @Test
    void baseFeeCarTallinnNoWeather() {
        when(weatherService.getLatestByStation("Tallinn-Harku")).thenReturn(Optional.empty());
        DeliveryFeeResponse resp = feeService.calculateFee("Tallinn", "Car", null);
        assertEquals(4.0, resp.getBaseFee(), 0.01);
        assertEquals(4.0, resp.getTotalFee(), 0.01);
    }

    @Test
    void atefBikeVeryCold() {
        WeatherObservation obs = new WeatherObservation("Tartu-Tõravere", null, -11.0, 0.0, null, LocalDateTime.now());
        when(weatherService.getLatestByStation("Tartu-Tõravere")).thenReturn(Optional.of(obs));
        DeliveryFeeResponse resp = feeService.calculateFee("Tartu", "Bike", null);
        assertEquals(1.0, resp.getAtef(), 0.01);
        assertEquals(2.5 + 1.0, resp.getTotalFee(), 0.01);
    }

    @Test
    void atefBikeChilly() {
        WeatherObservation obs = new WeatherObservation("Tartu-Tõravere", null, -5.0, 0.0, null, LocalDateTime.now());
        when(weatherService.getLatestByStation("Tartu-Tõravere")).thenReturn(Optional.of(obs));
        DeliveryFeeResponse resp = feeService.calculateFee("Tartu", "Bike", null);
        assertEquals(0.5, resp.getAtef(), 0.01);
        assertEquals(2.5 + 0.5, resp.getTotalFee(), 0.01);
    }

    @Test
    void wsefBikeWindy() {
        WeatherObservation obs = new WeatherObservation("Tartu-Tõravere", null, 5.0, 12.0, null, LocalDateTime.now());
        when(weatherService.getLatestByStation("Tartu-Tõravere")).thenReturn(Optional.of(obs));
        DeliveryFeeResponse resp = feeService.calculateFee("Tartu", "Bike", null);
        assertEquals(0.5, resp.getWsef(), 0.01);
        assertEquals(2.5 + 0.5, resp.getTotalFee(), 0.01);
    }

    @Test
    void wsefBikeForbidden() {
        WeatherObservation obs = new WeatherObservation("Tartu-Tõravere", null, 5.0, 21.0, null, LocalDateTime.now());
        when(weatherService.getLatestByStation("Tartu-Tõravere")).thenReturn(Optional.of(obs));
        assertThrows(ForbiddenVehicleException.class, () -> feeService.calculateFee("Tartu", "Bike", null));
    }

    @Test
    void wpefSnow() {
        WeatherObservation obs = new WeatherObservation("Pärnu", null, 0.0, 2.0, "Light snow shower", LocalDateTime.now());
        when(weatherService.getLatestByStation("Pärnu")).thenReturn(Optional.of(obs));
        DeliveryFeeResponse resp = feeService.calculateFee("Parnu", "Bike", null);
        assertEquals(1.0, resp.getWpef(), 0.01);
    }

    @Test
    void wpefRain() {
        WeatherObservation obs = new WeatherObservation("Pärnu", null, 0.0, 2.0, "Light rain", LocalDateTime.now());
        when(weatherService.getLatestByStation("Pärnu")).thenReturn(Optional.of(obs));
        DeliveryFeeResponse resp = feeService.calculateFee("Parnu", "Scooter", null);
        assertEquals(0.5, resp.getWpef(), 0.01);
    }

    @Test
    void wpefForbidden() {
        WeatherObservation obs = new WeatherObservation("Pärnu", null, 0.0, 2.0, "Glaze", LocalDateTime.now());
        when(weatherService.getLatestByStation("Pärnu")).thenReturn(Optional.of(obs));
        assertThrows(ForbiddenVehicleException.class, () -> feeService.calculateFee("Parnu", "Scooter", null));
    }

    @Test
    void historicalLookupUsesStationAt() {
        LocalDateTime at = LocalDateTime.of(2026, 3, 30, 12, 0);
        WeatherObservation obs = new WeatherObservation("Tallinn-Harku", null, -2.0, 3.0, null, at);
        when(weatherService.getClosestByStationAt("Tallinn-Harku", at)).thenReturn(Optional.of(obs));
        DeliveryFeeResponse resp = feeService.calculateFee("Tallinn", "Bike", at);
        assertEquals(0.5, resp.getAtef(), 0.01);
    }

}
