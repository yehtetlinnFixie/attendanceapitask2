package com.fixie.AttendanceAPIT2.exception;

public class EmployeeNotFoundException extends RuntimeException {

    // For standard message pattern
    public EmployeeNotFoundException(Long employeeId) {
        super("指定された社員IDが存在しません: " + employeeId);
    }

    // For custom messages
    public EmployeeNotFoundException(String message) {
        super(message);
    }
}
