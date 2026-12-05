package com.vms.backend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MaintenanceRecordRequest(
        @NotNull(message = "Service date is required")
        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate serviceDate,

        @NotBlank(message = "Type is required")
        @Size(max = 100, message = "Type must not exceed 100 characters")
        String type,

        @NotNull(message = "Cost is required")
        @DecimalMin(value = "0.0", inclusive = true, message = "Cost must be greater than or equal to 0")
        BigDecimal cost,

        @NotBlank(message = "Workshop vendor is required")
        @Size(max = 150, message = "Workshop vendor must not exceed 150 characters")
        String workshopVendor,

        @Size(max = 1000, message = "Notes must not exceed 1000 characters")
        String notes
) {
}
