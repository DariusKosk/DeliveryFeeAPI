package com.kosk.fujitsu.exceptions;

/**
 * Generic exception for errors interacting with external services (e.g. weather feed).
 */
public class ExternalServiceException extends RuntimeException {
    public ExternalServiceException(String message) { super(message); }
    public ExternalServiceException(String message, Throwable cause) { super(message, cause); }
}
