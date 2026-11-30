package com.vms.backend.exception;

public class DriverAlreadyAssignedException extends RuntimeException {

    public DriverAlreadyAssignedException(String message) {
        super(message);
    }
}
