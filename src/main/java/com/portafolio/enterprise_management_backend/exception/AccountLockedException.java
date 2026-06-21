package com.portafolio.enterprise_management_backend.exception;

public class AccountLockedException extends RuntimeException {
    public AccountLockedException() {
        super("Account is locked due to too many failed login attempts");
    }
}
