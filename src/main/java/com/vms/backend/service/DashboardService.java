package com.vms.backend.service;

import com.vms.backend.dto.DashboardSummaryResponse;
import com.vms.backend.entity.VehicleStatus;
import com.vms.backend.repository.DriverRepository;
import com.vms.backend.repository.MaintenanceRecordRepository;
import com.vms.backend.repository.VehicleDocumentRepository;
import com.vms.backend.repository.VehicleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class DashboardService {

    private static final int EXPIRING_SOON_DAYS = 30;
    private static final int MAINTENANCE_WINDOW_DAYS = 30;

    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final VehicleDocumentRepository vehicleDocumentRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;

    public DashboardService(
            VehicleRepository vehicleRepository,
            DriverRepository driverRepository,
            VehicleDocumentRepository vehicleDocumentRepository,
            MaintenanceRecordRepository maintenanceRecordRepository
    ) {
        this.vehicleRepository = vehicleRepository;
        this.driverRepository = driverRepository;
        this.vehicleDocumentRepository = vehicleDocumentRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary() {
        return getSummary(LocalDate.now());
    }

    @Transactional(readOnly = true)
    DashboardSummaryResponse getSummary(LocalDate referenceDate) {
        long totalVehicles = vehicleRepository.count();
        long activeVehicles = vehicleRepository.countByStatus(VehicleStatus.ACTIVE);
        long inactiveVehicles = vehicleRepository.countByStatus(VehicleStatus.INACTIVE);
        long maintenanceVehicles = vehicleRepository.countByStatus(VehicleStatus.MAINTENANCE);
        long totalDrivers = driverRepository.count();
        long expiredDocuments = vehicleDocumentRepository.countByExpiryDateBefore(referenceDate);
        long expiringSoonDocuments = vehicleDocumentRepository.countByExpiryDateBetween(
                referenceDate,
                referenceDate.plusDays(EXPIRING_SOON_DAYS)
        );
        long totalMaintenanceRecords = maintenanceRecordRepository.count();
        BigDecimal totalMaintenanceCost = maintenanceRecordRepository.sumTotalCost();
        if (totalMaintenanceCost == null) {
            totalMaintenanceCost = BigDecimal.ZERO;
        }
        long maintenanceCountLast30Days = maintenanceRecordRepository.countByServiceDateBetween(
                referenceDate.minusDays(MAINTENANCE_WINDOW_DAYS),
                referenceDate
        );

        return new DashboardSummaryResponse(
                totalVehicles,
                activeVehicles,
                inactiveVehicles,
                maintenanceVehicles,
                totalDrivers,
                expiredDocuments,
                expiringSoonDocuments,
                totalMaintenanceRecords,
                totalMaintenanceCost,
                maintenanceCountLast30Days
        );
    }
}
