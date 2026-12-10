package com.example.studentapi.exception;

/**
 * Thrown when trying to create or update a student with an email that already exists.
 */
public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException(String message) {
        super(message);
    }
}
