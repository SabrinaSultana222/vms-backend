package com.vms.backend.entity;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum DriverStatus {
    ACTIVE,
    INACTIVE;

    @JsonCreator
    public static DriverStatus fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        for (DriverStatus status : values()) {
            if (status.name().equalsIgnoreCase(value.trim())) {
                return status;
            }
        }
        throw new IllegalArgumentException("Invalid status: '" + value + "'. Allowed values: ACTIVE, INACTIVE");
    }
}
