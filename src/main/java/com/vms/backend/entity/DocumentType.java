package com.vms.backend.entity;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum DocumentType {
    REGISTRATION,
    TAX_TOKEN,
    INSURANCE,
    FITNESS_CERTIFICATE,
    OTHER;

    @JsonCreator
    public static DocumentType fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        for (DocumentType type : values()) {
            if (type.name().equalsIgnoreCase(value.trim())) {
                return type;
            }
        }
        throw new IllegalArgumentException(
                "Invalid documentType: '" + value + "'. Allowed values: REGISTRATION, TAX_TOKEN, INSURANCE, FITNESS_CERTIFICATE, OTHER"
        );
    }
}
