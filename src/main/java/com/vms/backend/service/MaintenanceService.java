package com.vms.backend.service;

import com.vms.backend.dto.MaintenanceRecordRequest;
import com.vms.backend.dto.MaintenanceRecordResponse;
import com.vms.backend.dto.PageResponse;
import com.vms.backend.entity.MaintenanceRecord;
import com.vms.backend.entity.Vehicle;
import com.vms.backend.exception.ResourceNotFoundException;
import com.vms.backend.repository.MaintenanceRecordRepository;
import com.vms.backend.repository.VehicleRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
public class MaintenanceService {

    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final VehicleRepository vehicleRepository;

    public MaintenanceService(
            MaintenanceRecordRepository maintenanceRecordRepository,
            VehicleRepository vehicleRepository
    ) {
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.vehicleRepository = vehicleRepository;
    }

    @Transactional
    public MaintenanceRecordResponse createMaintenanceRecord(Long vehicleId, @Valid MaintenanceRecordRequest request) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + vehicleId));

        MaintenanceRecord record = new MaintenanceRecord();
        record.setVehicle(vehicle);
        applyRequestFields(record, request);

        MaintenanceRecord saved = maintenanceRecordRepository.save(record);
        return MaintenanceRecordResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<MaintenanceRecordResponse> getMaintenanceHistory(Long vehicleId, int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("Page index must not be less than zero");
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("Page size must be between 1 and 100");
        }
        if (!vehicleRepository.existsById(vehicleId)) {
            throw new ResourceNotFoundException("Vehicle not found with id: " + vehicleId);
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Order.desc("serviceDate"), Sort.Order.desc("id"))
        );
        Page<MaintenanceRecord> recordPage = maintenanceRecordRepository.findByVehicleId(vehicleId, pageable);
        return PageResponse.fromPage(recordPage.map(MaintenanceRecordResponse::fromEntity));
    }

    @Transactional
    public MaintenanceRecordResponse updateMaintenanceRecord(Long id, @Valid MaintenanceRecordRequest request) {
        MaintenanceRecord record = maintenanceRecordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance record not found with id: " + id));

        applyRequestFields(record, request);
        MaintenanceRecord updated = maintenanceRecordRepository.save(record);
        return MaintenanceRecordResponse.fromEntity(updated);
    }

    @Transactional
    public void deleteMaintenanceRecord(Long id) {
        if (!maintenanceRecordRepository.existsById(id)) {
            throw new ResourceNotFoundException("Maintenance record not found with id: " + id);
        }
        maintenanceRecordRepository.deleteById(id);
    }

    private void applyRequestFields(MaintenanceRecord record, MaintenanceRecordRequest request) {
        record.setServiceDate(request.serviceDate());
        record.setType(request.type().trim());
        record.setCost(request.cost());
        record.setWorkshopVendor(request.workshopVendor().trim());
        String notes = (request.notes() != null && !request.notes().isBlank()) ? request.notes().trim() : null;
        record.setNotes(notes);
    }
}
