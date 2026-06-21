package com.portafolio.enterprise_management_backend.exception;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException() {
        super("Invalid credentials");
    }
}
