/*
 * InvalidPasswordException.java
 *
 * Version 2.0
 *
 * Author: Elene Margalitadze
 *
 * Copyright (c) 2026 Elene Margalitadze
 *
 * 24 December 2026
 *
 * Thrown when the current password given by the user is wrong.
 */
package ge.melodia.exception;

/**
 * Results in HTTP 400 Bad Request.
 */
public class InvalidPasswordException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidPasswordException(String message) {
        super(message);
    }
}
