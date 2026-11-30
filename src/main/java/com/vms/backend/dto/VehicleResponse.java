package com.vms.backend.dto;

import com.vms.backend.entity.Vehicle;
import com.vms.backend.entity.VehicleStatus;

public record VehicleResponse(
        Long id,
        String vehicleNumber,
        String company,
        String type,
        String brand,
        String model,
        VehicleStatus status,
        Long driverId,
        String driverName
) {
    public VehicleResponse(Long id, String vehicleNumber, String company, String type, String brand, String model, VehicleStatus status) {
        this(id, vehicleNumber, company, type, brand, model, status, null, null);
    }

    public static VehicleResponse fromEntity(Vehicle vehicle) {
        if (vehicle == null) {
            return null;
        }
        Long driverId = vehicle.getDriver() != null ? vehicle.getDriver().getId() : null;
        String driverName = vehicle.getDriver() != null ? vehicle.getDriver().getFullName() : null;
        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getVehicleNumber(),
                vehicle.getCompany(),
                vehicle.getType(),
                vehicle.getBrand(),
                vehicle.getModel(),
                vehicle.getStatus(),
                driverId,
                driverName
        );
    }

    public Long getId() {
        return id;
    }

    public String getVehicleNumber() {
        return vehicleNumber;
    }

    public String getCompany() {
        return company;
    }

    public String getType() {
        return type;
    }

    public String getBrand() {
        return brand;
    }

    public String getModel() {
        return model;
    }

    public VehicleStatus getStatus() {
        return status;
    }

    public Long getDriverId() {
        return driverId;
    }

    public String getDriverName() {
        return driverName;
    }
}
