package com.kosk.fujitsu.exceptions;

/**
 * Thrown when the selected vehicle type should not be used due to dangerous
 * weather conditions (wind, hail, glaze, thunder, etc.).
 */
public class ForbiddenVehicleException extends RuntimeException {
    public ForbiddenVehicleException(String message) { super(message); }
    public ForbiddenVehicleException(String message, Throwable cause) { super(message, cause); }
}
