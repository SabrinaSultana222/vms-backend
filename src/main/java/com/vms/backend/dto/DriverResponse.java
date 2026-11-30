package com.vms.backend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.vms.backend.entity.Driver;
import com.vms.backend.entity.DriverStatus;

import java.time.LocalDate;

public record DriverResponse(
        Long id,
        String fullName,
        String phone,
        String email,
        String licenseNumber,
        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate licenseExpiryDate,
        DriverStatus status
) {
    public static DriverResponse fromEntity(Driver driver) {
        if (driver == null) {
            return null;
        }
        return new DriverResponse(
                driver.getId(),
                driver.getFullName(),
                driver.getPhone(),
                driver.getEmail(),
                driver.getLicenseNumber(),
                driver.getLicenseExpiryDate(),
                driver.getStatus()
        );
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public LocalDate getLicenseExpiryDate() {
        return licenseExpiryDate;
    }

    public DriverStatus getStatus() {
        return status;
    }
}
