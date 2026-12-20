package com.ticketsystem.exception;

/**
 * Thrown when a user tries to register with an email that is already taken.
 */
public class EmailAlreadyExistsException extends RuntimeException {

    public EmailAlreadyExistsException(String message) {
        super(message);
    }
}
