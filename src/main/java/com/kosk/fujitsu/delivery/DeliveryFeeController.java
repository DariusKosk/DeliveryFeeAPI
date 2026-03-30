package com.kosk.fujitsu.delivery;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kosk.fujitsu.exceptions.ForbiddenVehicleException;
import com.kosk.fujitsu.exceptions.UnsupportedCityException;
import com.kosk.fujitsu.exceptions.UnsupportedVehicleTypeException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Map;

/**
 * API for calculating delivery fees.
 *
 * Example: GET /api/delivery-fee?city=Tallinn&vehicleType=Bike
 */
@RestController
@RequestMapping("/api")
public class DeliveryFeeController {

    private final DeliveryFeeService feeService;

    public DeliveryFeeController(DeliveryFeeService feeService) {
        this.feeService = feeService;
    }

    /**
     * Calculate the delivery fee and return a breakdown.
     *
     * Pass `city` and `vehicleType`. Optionally pass `datetime` (ISO 8601)
     * to use historical weather data.
     */
    @GetMapping("/delivery-fee")
    public ResponseEntity<?> getFee(@RequestParam("city") String city,
                                    @RequestParam("vehicleType") String vehicleType,
                                    @RequestParam(value = "datetime", required = false) String datetime) {

        LocalDateTime at = null;
        if (datetime != null && !datetime.isBlank()) {
            try {
                at = parseFlexibleDateTime(datetime.trim());
            } catch (DateTimeParseException ex) {
                return ResponseEntity.badRequest().body(Map.of("error", "Invalid datetime format. Use ISO 8601, e.g. 2001-01-01T15:00:00Z"));
            }
        }

        try {
            DeliveryFeeResponse resp = feeService.calculateFee(city, vehicleType, at);
            return ResponseEntity.ok(resp);
        } catch (UnsupportedCityException | UnsupportedVehicleTypeException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        } catch (ForbiddenVehicleException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage()));
        } catch (IllegalArgumentException ex) {
            // fallback for any remaining illegal arguments
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", "Internal error"));
        }
    }

    /**
     * Try to parse a user-provided datetime flexibly.
     * Supported inputs:
     * - full ISO offset: 2026-03-30T15:45:38Z or with +03:00
     * - local date-time: 2026-03-30T15:45:38 or 2026-03-30T15:45
     * - date with hour: 2026-03-30T15
     * - date only: 2026-03-30
     *
     * If only a date or hour is provided, missing fields default to 0 (midnight or :00 minutes).
     */
    private LocalDateTime parseFlexibleDateTime(String s) {
        // First try full offset-aware parse
        try {
            OffsetDateTime odt = OffsetDateTime.parse(s);
            return odt.toLocalDateTime();
        } catch (DateTimeParseException ignored) {}

        // Try strict LocalDateTime (e.g. with minutes/seconds)
        try {
            return LocalDateTime.parse(s);
        } catch (DateTimeParseException ignored) {}

        // Accept date, date+hour, date+hour:minute, date+hour:minute:second (no offset)
        Pattern p = Pattern.compile("^(\\d{4}-\\d{2}-\\d{2})(?:[T ](\\d{1,2})(?::(\\d{1,2}))?(?::(\\d{1,2}))?)?$");
        Matcher m = p.matcher(s);
        if (m.matches()) {
            LocalDate date = LocalDate.parse(m.group(1));
            String hourStr = m.group(2);
            String minStr = m.group(3);
            String secStr = m.group(4);
            int hour = hourStr == null ? 0 : Integer.parseInt(hourStr);
            int min = minStr == null ? 0 : Integer.parseInt(minStr);
            int sec = secStr == null ? 0 : Integer.parseInt(secStr);
            return LocalDateTime.of(date, LocalTime.of(hour, min, sec));
        }

        throw new DateTimeParseException("Cannot parse datetime", s, 0);
    }
}
