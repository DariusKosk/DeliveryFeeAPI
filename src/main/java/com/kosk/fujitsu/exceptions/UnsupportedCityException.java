package com.kosk.fujitsu.exceptions;

/**
 * Thrown when a requested city is not supported by the delivery fee calculator.
 */
public class UnsupportedCityException extends IllegalArgumentException {
    public UnsupportedCityException(String city) { super("Unsupported city: " + city); }
}
