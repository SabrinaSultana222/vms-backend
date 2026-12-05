package com.vms.backend.entity;

import java.time.LocalDate;

public enum ExpiryStatus {
    EXPIRED,
    EXPIRING_SOON,
    VALID;

    private static final int EXPIRING_SOON_DAYS = 30;

    public static ExpiryStatus compute(LocalDate expiryDate) {
        return compute(expiryDate, LocalDate.now());
    }

    public static ExpiryStatus compute(LocalDate expiryDate, LocalDate referenceDate) {
        if (expiryDate == null) {
            throw new IllegalArgumentException("Expiry date must not be null");
        }
        if (expiryDate.isBefore(referenceDate)) {
            return EXPIRED;
        }
        if (!expiryDate.isAfter(referenceDate.plusDays(EXPIRING_SOON_DAYS))) {
            return EXPIRING_SOON;
        }
        return VALID;
    }
}
