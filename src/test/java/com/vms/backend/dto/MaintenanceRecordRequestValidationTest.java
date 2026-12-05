package com.vms.backend.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MaintenanceRecordRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    @Test
    @DisplayName("valid MaintenanceRecordRequest passes validation")
    void validRequest_hasNoViolations() {
        MaintenanceRecordRequest request = new MaintenanceRecordRequest(
                LocalDate.of(2026, 5, 10),
                "Oil Change",
                new BigDecimal("125.50"),
                "City Auto Workshop",
                "Changed synthetic oil and filter"
        );

        Set<ConstraintViolation<MaintenanceRecordRequest>> violations = validator.validate(request);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("MaintenanceRecordRequest with zero cost and null notes is valid")
    void zeroCostAndNullNotes_hasNoViolations() {
        MaintenanceRecordRequest request = new MaintenanceRecordRequest(
                LocalDate.of(2026, 5, 10),
                "Warranty Inspection",
                BigDecimal.ZERO,
                "Authorized Service Center",
                null
        );

        Set<ConstraintViolation<MaintenanceRecordRequest>> violations = validator.validate(request);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("MaintenanceRecordRequest with negative cost fails validation")
    void negativeCost_failsValidation() {
        MaintenanceRecordRequest request = new MaintenanceRecordRequest(
                LocalDate.of(2026, 5, 10),
                "Oil Change",
                new BigDecimal("-0.01"),
                "City Auto Workshop",
                null
        );

        Set<ConstraintViolation<MaintenanceRecordRequest>> violations = validator.validate(request);
        assertThat(violations).hasSize(1);
        assertThat(violations)
                .extracting(ConstraintViolation::getMessage)
                .contains("Cost must be greater than or equal to 0");
    }

    @Test
    @DisplayName("MaintenanceRecordRequest with missing required fields fails validation")
    void missingRequiredFields_failsValidation() {
        MaintenanceRecordRequest request = new MaintenanceRecordRequest(
                null,
                " ",
                null,
                "",
                null
        );

        Set<ConstraintViolation<MaintenanceRecordRequest>> violations = validator.validate(request);
        assertThat(violations).hasSize(4);
    }
}
