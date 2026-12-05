package com.vms.backend.dto;

import java.math.BigDecimal;

public record DashboardSummaryResponse(
        long totalVehicles,
        long activeVehicles,
        long inactiveVehicles,
        long maintenanceVehicles,
        long totalDrivers,
        long expiredDocuments,
        long expiringSoonDocuments,
        long totalMaintenanceRecords,
        BigDecimal totalMaintenanceCost,
        long maintenanceCountLast30Days
) {
}
