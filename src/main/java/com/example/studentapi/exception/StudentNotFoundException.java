package com.example.studentapi.exception;

/**
 * Thrown when a requested student ID does not exist in the database.
 */
public class StudentNotFoundException extends RuntimeException {

    public StudentNotFoundException(String message) {
        super(message);
    }
}
