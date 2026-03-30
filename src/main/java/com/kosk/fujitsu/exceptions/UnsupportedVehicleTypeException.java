package com.kosk.fujitsu.exceptions;

/**
 * Thrown when a requested vehicle type is not supported by the delivery fee calculator.
 */
public class UnsupportedVehicleTypeException extends IllegalArgumentException {
    public UnsupportedVehicleTypeException(String vehicleType) { super("Unsupported vehicle type: " + vehicleType); }
}
