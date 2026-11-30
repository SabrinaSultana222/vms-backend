package com.vms.backend.dto;

public record AssignDriverRequest(
        Long driverId
) {
    public Long getDriverId() {
        return driverId;
    }
}
