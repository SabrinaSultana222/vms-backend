package com.vms.backend.dto;

import com.vms.backend.entity.DriverStatus;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DriverRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    @Test
    @DisplayName("valid DriverRequest passes validation with zero violations")
    void validDriverRequest_hasNoViolations() {
        DriverRequest request = new DriverRequest(
                "John Doe",
                "+1234567890",
                "john@example.com",
                "DL-998877",
                LocalDate.of(2028, 12, 31),
                DriverStatus.ACTIVE
        );

        Set<ConstraintViolation<DriverRequest>> violations = validator.validate(request);

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("DriverRequest with null email is valid since email is optional")
    void nullEmail_hasNoViolations() {
        DriverRequest request = new DriverRequest(
                "John Doe",
                "+1234567890",
                null,
                "DL-998877",
                LocalDate.of(2028, 12, 31),
                DriverStatus.ACTIVE
        );

        Set<ConstraintViolation<DriverRequest>> violations = validator.validate(request);

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("DriverRequest with invalid email format fails validation")
    void invalidEmail_failsValidation() {
        DriverRequest request = new DriverRequest(
                "John Doe",
                "+1234567890",
                "invalid-email-format",
                "DL-998877",
                LocalDate.of(2028, 12, 31),
                DriverStatus.ACTIVE
        );

        Set<ConstraintViolation<DriverRequest>> violations = validator.validate(request);

        assertThat(violations).isNotEmpty();
        assertThat(violations)
                .extracting(ConstraintViolation::getMessage)
                .contains("Email must be a valid email address");
    }

    @Test
    @DisplayName("DriverRequest with blank required fields fails validation")
    void blankRequiredFields_failValidation() {
        DriverRequest request = new DriverRequest(
                "",
                "",
                null,
                "",
                null,
                null
        );

        Set<ConstraintViolation<DriverRequest>> violations = validator.validate(request);

        assertThat(violations).hasSize(5);
    }
}
