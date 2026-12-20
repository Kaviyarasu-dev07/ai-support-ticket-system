package com.ticketsystem.exception;

/**
 * Thrown when a requested entity (e.g., ticket or user) does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
