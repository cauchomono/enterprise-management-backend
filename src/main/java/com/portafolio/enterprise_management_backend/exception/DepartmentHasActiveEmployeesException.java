package com.portafolio.enterprise_management_backend.exception;

public class DepartmentHasActiveEmployeesException extends RuntimeException {

    public DepartmentHasActiveEmployeesException(Long id) {
        super("Department " + id + " still has active employees");
    }
}
