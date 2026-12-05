package com.vms.backend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.vms.backend.entity.MaintenanceRecord;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MaintenanceRecordResponse(
        Long id,
        Long vehicleId,
        String vehicleNumber,
        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate serviceDate,
        String type,
        BigDecimal cost,
        String workshopVendor,
        String notes
) {
    public static MaintenanceRecordResponse fromEntity(MaintenanceRecord record) {
        if (record == null) {
            return null;
        }
        Long vehicleId = record.getVehicle() != null ? record.getVehicle().getId() : null;
        String vehicleNumber = record.getVehicle() != null ? record.getVehicle().getVehicleNumber() : null;
        return new MaintenanceRecordResponse(
                record.getId(),
                vehicleId,
                vehicleNumber,
                record.getServiceDate(),
                record.getType(),
                record.getCost(),
                record.getWorkshopVendor(),
                record.getNotes()
        );
    }
}
