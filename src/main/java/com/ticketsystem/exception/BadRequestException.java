package com.ticketsystem.exception;

/**
 * Thrown when a request breaks a business rule (e.g., assigning a ticket to a regular USER).
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
