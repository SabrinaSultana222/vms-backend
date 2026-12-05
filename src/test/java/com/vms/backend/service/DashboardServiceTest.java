package com.vms.backend.service;

import com.vms.backend.dto.DashboardSummaryResponse;
import com.vms.backend.entity.VehicleStatus;
import com.vms.backend.repository.DriverRepository;
import com.vms.backend.repository.MaintenanceRecordRepository;
import com.vms.backend.repository.VehicleDocumentRepository;
import com.vms.backend.repository.VehicleRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private VehicleDocumentRepository vehicleDocumentRepository;

    @Mock
    private MaintenanceRecordRepository maintenanceRecordRepository;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    @DisplayName("getSummary aggregates all repository counts and sums accurately")
    void getSummary_returnsAggregatedMetrics() {
        LocalDate referenceDate = LocalDate.of(2026, 12, 5);
        LocalDate expiryWindowEnd = referenceDate.plusDays(30);
        LocalDate maintenanceWindowStart = referenceDate.minusDays(30);

        when(vehicleRepository.count()).thenReturn(12L);
        when(vehicleRepository.countByStatus(VehicleStatus.ACTIVE)).thenReturn(7L);
        when(vehicleRepository.countByStatus(VehicleStatus.INACTIVE)).thenReturn(2L);
        when(vehicleRepository.countByStatus(VehicleStatus.MAINTENANCE)).thenReturn(3L);
        when(driverRepository.count()).thenReturn(9L);
        when(vehicleDocumentRepository.countByExpiryDateBefore(referenceDate)).thenReturn(4L);
        when(vehicleDocumentRepository.countByExpiryDateBetween(referenceDate, expiryWindowEnd)).thenReturn(5L);
        when(maintenanceRecordRepository.count()).thenReturn(20L);
        when(maintenanceRecordRepository.sumTotalCost()).thenReturn(new BigDecimal("4321.50"));
        when(maintenanceRecordRepository.countByServiceDateBetween(maintenanceWindowStart, referenceDate)).thenReturn(6L);

        DashboardSummaryResponse summary = dashboardService.getSummary(referenceDate);

        assertThat(summary.totalVehicles()).isEqualTo(12L);
        assertThat(summary.activeVehicles()).isEqualTo(7L);
        assertThat(summary.inactiveVehicles()).isEqualTo(2L);
        assertThat(summary.maintenanceVehicles()).isEqualTo(3L);
        assertThat(summary.totalDrivers()).isEqualTo(9L);
        assertThat(summary.expiredDocuments()).isEqualTo(4L);
        assertThat(summary.expiringSoonDocuments()).isEqualTo(5L);
        assertThat(summary.totalMaintenanceRecords()).isEqualTo(20L);
        assertThat(summary.totalMaintenanceCost()).isEqualByComparingTo("4321.50");
        assertThat(summary.maintenanceCountLast30Days()).isEqualTo(6L);

        verify(vehicleDocumentRepository).countByExpiryDateBefore(referenceDate);
        verify(vehicleDocumentRepository).countByExpiryDateBetween(referenceDate, expiryWindowEnd);
        verify(maintenanceRecordRepository).countByServiceDateBetween(maintenanceWindowStart, referenceDate);
    }

    @Test
    @DisplayName("getSummary defaults totalMaintenanceCost to zero when repository sum is null")
    void getSummary_nullMaintenanceCost_defaultsToZero() {
        LocalDate referenceDate = LocalDate.of(2026, 12, 5);

        when(vehicleRepository.count()).thenReturn(0L);
        when(vehicleRepository.countByStatus(VehicleStatus.ACTIVE)).thenReturn(0L);
        when(vehicleRepository.countByStatus(VehicleStatus.INACTIVE)).thenReturn(0L);
        when(vehicleRepository.countByStatus(VehicleStatus.MAINTENANCE)).thenReturn(0L);
        when(driverRepository.count()).thenReturn(0L);
        when(vehicleDocumentRepository.countByExpiryDateBefore(referenceDate)).thenReturn(0L);
        when(vehicleDocumentRepository.countByExpiryDateBetween(referenceDate, referenceDate.plusDays(30))).thenReturn(0L);
        when(maintenanceRecordRepository.count()).thenReturn(0L);
        when(maintenanceRecordRepository.sumTotalCost()).thenReturn(null);
        when(maintenanceRecordRepository.countByServiceDateBetween(referenceDate.minusDays(30), referenceDate)).thenReturn(0L);

        DashboardSummaryResponse summary = dashboardService.getSummary(referenceDate);

        assertThat(summary.totalMaintenanceCost()).isEqualByComparingTo(BigDecimal.ZERO);
    }
}
