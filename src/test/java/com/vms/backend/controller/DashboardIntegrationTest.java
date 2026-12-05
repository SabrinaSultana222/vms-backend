package com.vms.backend.controller;

import com.vms.backend.entity.DocumentType;
import com.vms.backend.entity.Driver;
import com.vms.backend.entity.DriverStatus;
import com.vms.backend.entity.MaintenanceRecord;
import com.vms.backend.entity.Vehicle;
import com.vms.backend.entity.VehicleDocument;
import com.vms.backend.entity.VehicleStatus;
import com.vms.backend.repository.DriverRepository;
import com.vms.backend.repository.MaintenanceRecordRepository;
import com.vms.backend.repository.VehicleDocumentRepository;
import com.vms.backend.repository.VehicleRepository;
import com.vms.backend.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DashboardIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private VehicleDocumentRepository vehicleDocumentRepository;

    @Autowired
    private MaintenanceRecordRepository maintenanceRecordRepository;

    private String jwtToken;

    @BeforeEach
    void setUp() {
        maintenanceRecordRepository.deleteAll();
        vehicleDocumentRepository.deleteAll();
        vehicleRepository.deleteAll();
        driverRepository.deleteAll();

        jwtToken = jwtService.generateToken("admin@vms.test");
    }

    @Test
    @DisplayName("GET /api/dashboard/summary returns 401 when unauthenticated")
    void getSummary_withoutJwt_returns401() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/dashboard/summary returns zeroes when database is empty")
    void getSummary_emptyDatabase_returnsZeroes() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + jwtToken)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVehicles").value(0))
                .andExpect(jsonPath("$.activeVehicles").value(0))
                .andExpect(jsonPath("$.inactiveVehicles").value(0))
                .andExpect(jsonPath("$.maintenanceVehicles").value(0))
                .andExpect(jsonPath("$.totalDrivers").value(0))
                .andExpect(jsonPath("$.expiredDocuments").value(0))
                .andExpect(jsonPath("$.expiringSoonDocuments").value(0))
                .andExpect(jsonPath("$.totalMaintenanceRecords").value(0))
                .andExpect(jsonPath("$.totalMaintenanceCost").value(0))
                .andExpect(jsonPath("$.maintenanceCountLast30Days").value(0));
    }

    @Test
    @DisplayName("GET /api/dashboard/summary aggregates persisted records accurately with valid JWT")
    void getSummary_populatedDatabase_returnsAggregatedSummary() throws Exception {
        LocalDate today = LocalDate.now();

        Driver d1 = driverRepository.save(new Driver(
                "John Doe", "+1-555-0001", "john@vms.test", "DL-1001", today.plusYears(2), DriverStatus.ACTIVE
        ));
        driverRepository.save(new Driver(
                "Jane Roe", "+1-555-0002", "jane@vms.test", "DL-1002", today.plusYears(1), DriverStatus.INACTIVE
        ));

        Vehicle v1 = new Vehicle("DHK-10-0001", "Acme", "Truck", "Volvo", "FH16", VehicleStatus.ACTIVE);
        v1.setDriver(d1);
        v1 = vehicleRepository.save(v1);
        Vehicle v2 = vehicleRepository.save(
                new Vehicle("DHK-10-0002", "Acme", "Van", "Ford", "Transit", VehicleStatus.INACTIVE)
        );
        Vehicle v3 = vehicleRepository.save(
                new Vehicle("DHK-10-0003", "Acme", "Sedan", "Toyota", "Corolla", VehicleStatus.MAINTENANCE)
        );

        // 1 expired, 2 expiring soon (today and today+30), 1 valid (today+31)
        vehicleDocumentRepository.save(new VehicleDocument(
                v1, DocumentType.TAX_TOKEN, today.minusDays(1),
                "tax.pdf", "doc-1.pdf", "application/pdf", 100L, Instant.now()
        ));
        vehicleDocumentRepository.save(new VehicleDocument(
                v1, DocumentType.INSURANCE, today,
                "ins.pdf", "doc-2.pdf", "application/pdf", 100L, Instant.now()
        ));
        vehicleDocumentRepository.save(new VehicleDocument(
                v2, DocumentType.FITNESS_CERTIFICATE, today.plusDays(30),
                "fit.pdf", "doc-3.pdf", "application/pdf", 100L, Instant.now()
        ));
        vehicleDocumentRepository.save(new VehicleDocument(
                v3, DocumentType.REGISTRATION, today.plusDays(31),
                "reg.pdf", "doc-4.pdf", "application/pdf", 100L, Instant.now()
        ));

        // 2 within last 30 days (today and today-30), 1 older (today-31)
        maintenanceRecordRepository.save(new MaintenanceRecord(
                v1, today, "Oil Change", new BigDecimal("150.25"), "Shop A", null
        ));
        maintenanceRecordRepository.save(new MaintenanceRecord(
                v2, today.minusDays(30), "Brake Service", new BigDecimal("300.50"), "Shop B", null
        ));
        maintenanceRecordRepository.save(new MaintenanceRecord(
                v3, today.minusDays(31), "Inspection", new BigDecimal("100.00"), "Shop C", null
        ));

        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + jwtToken)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVehicles").value(3))
                .andExpect(jsonPath("$.activeVehicles").value(1))
                .andExpect(jsonPath("$.inactiveVehicles").value(1))
                .andExpect(jsonPath("$.maintenanceVehicles").value(1))
                .andExpect(jsonPath("$.totalDrivers").value(2))
                .andExpect(jsonPath("$.expiredDocuments").value(1))
                .andExpect(jsonPath("$.expiringSoonDocuments").value(2))
                .andExpect(jsonPath("$.totalMaintenanceRecords").value(3))
                .andExpect(jsonPath("$.totalMaintenanceCost").value(550.75))
                .andExpect(jsonPath("$.maintenanceCountLast30Days").value(2));
    }
}
