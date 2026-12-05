package com.vms.backend.controller;

import com.vms.backend.dto.MaintenanceRecordRequest;
import com.vms.backend.dto.MaintenanceRecordResponse;
import com.vms.backend.dto.PageResponse;
import com.vms.backend.service.MaintenanceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MaintenanceController {

    private final MaintenanceService maintenanceService;

    public MaintenanceController(MaintenanceService maintenanceService) {
        this.maintenanceService = maintenanceService;
    }

    @PostMapping("/api/vehicles/{vehicleId}/maintenance")
    public ResponseEntity<MaintenanceRecordResponse> createMaintenanceRecord(
            @PathVariable Long vehicleId,
            @Valid @RequestBody MaintenanceRecordRequest request
    ) {
        MaintenanceRecordResponse response = maintenanceService.createMaintenanceRecord(vehicleId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/api/vehicles/{vehicleId}/maintenance")
    public ResponseEntity<PageResponse<MaintenanceRecordResponse>> getMaintenanceHistory(
            @PathVariable Long vehicleId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        PageResponse<MaintenanceRecordResponse> response = maintenanceService.getMaintenanceHistory(vehicleId, page, size);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/api/maintenance/{id}")
    public ResponseEntity<MaintenanceRecordResponse> updateMaintenanceRecord(
            @PathVariable Long id,
            @Valid @RequestBody MaintenanceRecordRequest request
    ) {
        MaintenanceRecordResponse response = maintenanceService.updateMaintenanceRecord(id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/api/maintenance/{id}")
    public ResponseEntity<Void> deleteMaintenanceRecord(@PathVariable Long id) {
        maintenanceService.deleteMaintenanceRecord(id);
        return ResponseEntity.noContent().build();
    }
}
