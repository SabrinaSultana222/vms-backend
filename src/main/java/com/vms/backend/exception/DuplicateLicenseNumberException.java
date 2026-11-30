package com.vms.backend.exception;

public class DuplicateLicenseNumberException extends RuntimeException {

    private final String licenseNumber;

    public DuplicateLicenseNumberException(String message) {
        super(message);
        this.licenseNumber = null;
    }

    public DuplicateLicenseNumberException(String licenseNumber, String message) {
        super(message);
        this.licenseNumber = licenseNumber;
    }

    public static DuplicateLicenseNumberException forLicenseNumber(String licenseNumber) {
        return new DuplicateLicenseNumberException(
                licenseNumber,
                "Driver already exists with license number: " + licenseNumber
        );
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }
}
