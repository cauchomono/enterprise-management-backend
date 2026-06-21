package com.portafolio.enterprise_management_backend.exception;

public class TooManyRequestsException extends RuntimeException {
    public TooManyRequestsException() {
        super("Too many login attempts from this IP. Please try again later.");
    }
}
