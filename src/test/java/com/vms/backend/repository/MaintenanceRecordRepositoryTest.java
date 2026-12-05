package com.vms.backend.repository;

import com.vms.backend.entity.MaintenanceRecord;
import com.vms.backend.entity.Vehicle;
import com.vms.backend.entity.VehicleStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class MaintenanceRecordRepositoryTest {

    @Autowired
    private MaintenanceRecordRepository maintenanceRecordRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    private Vehicle vehicle;

    @BeforeEach
    void setUp() {
        maintenanceRecordRepository.deleteAll();
        vehicleRepository.deleteAll();

        vehicle = vehicleRepository.save(
                new Vehicle("DHK-11-2233", "Acme Corp", "Truck", "Volvo", "FH16", VehicleStatus.ACTIVE)
        );
        Vehicle otherVehicle = vehicleRepository.save(
                new Vehicle("CTG-22-3344", "Acme Corp", "Van", "Ford", "Transit", VehicleStatus.ACTIVE)
        );

        maintenanceRecordRepository.save(new MaintenanceRecord(
                vehicle, LocalDate.of(2026, 1, 15), "Oil Change", new BigDecimal("100.00"), "Shop A", null
        ));
        maintenanceRecordRepository.save(new MaintenanceRecord(
                vehicle, LocalDate.of(2026, 3, 20), "Brake Service", new BigDecimal("250.00"), "Shop B", "Pads replaced"
        ));
        maintenanceRecordRepository.save(new MaintenanceRecord(
                vehicle, LocalDate.of(2026, 2, 10), "Tire Rotation", new BigDecimal("60.00"), "Shop A", null
        ));
        maintenanceRecordRepository.save(new MaintenanceRecord(
                otherVehicle, LocalDate.of(2026, 4, 1), "Inspection", new BigDecimal("80.00"), "Shop C", null
        ));
    }

    @Test
    @DisplayName("findByVehicleId returns paged records for that vehicle ordered newest serviceDate first")
    void findByVehicleId_orderedNewestFirstAndPaged() {
        PageRequest page0Request = PageRequest.of(
                0, 2, Sort.by(Sort.Order.desc("serviceDate"), Sort.Order.desc("id"))
        );
        Page<MaintenanceRecord> page0 = maintenanceRecordRepository.findByVehicleId(vehicle.getId(), page0Request);

        assertThat(page0.getTotalElements()).isEqualTo(3);
        assertThat(page0.getTotalPages()).isEqualTo(2);
        assertThat(page0.getContent()).hasSize(2);
        assertThat(page0.getContent().get(0).getServiceDate()).isEqualTo(LocalDate.of(2026, 3, 20));
        assertThat(page0.getContent().get(1).getServiceDate()).isEqualTo(LocalDate.of(2026, 2, 10));

        PageRequest page1Request = PageRequest.of(
                1, 2, Sort.by(Sort.Order.desc("serviceDate"), Sort.Order.desc("id"))
        );
        Page<MaintenanceRecord> page1 = maintenanceRecordRepository.findByVehicleId(vehicle.getId(), page1Request);

        assertThat(page1.getContent()).hasSize(1);
        assertThat(page1.getContent().get(0).getServiceDate()).isEqualTo(LocalDate.of(2026, 1, 15));
    }

    @Test
    @DisplayName("sumTotalCost returns total cost or 0 when empty")
    void sumTotalCost_returnsSumAndZeroWhenEmpty() {
        assertThat(maintenanceRecordRepository.sumTotalCost()).isEqualByComparingTo("490.00");

        maintenanceRecordRepository.deleteAll();
        assertThat(maintenanceRecordRepository.sumTotalCost()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("countByServiceDateBetween includes boundary dates and excludes out-of-range dates")
    void countByServiceDateBetween_respectsBoundaries() {
        LocalDate end = LocalDate.of(2026, 3, 20);
        LocalDate start = end.minusDays(30); // 2026-02-18

        // Setup has: 2026-01-15 (before), 2026-02-10 (before), 2026-03-20 (on end), 2026-04-01 (after)
        // Add boundary record on start date (2026-02-18)
        maintenanceRecordRepository.save(new MaintenanceRecord(
                vehicle, start, "Boundary Service", new BigDecimal("50.00"), "Shop D", null
        ));

        assertThat(maintenanceRecordRepository.countByServiceDateBetween(start, end)).isEqualTo(2);
    }
}
