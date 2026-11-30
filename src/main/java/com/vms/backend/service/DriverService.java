package com.vms.backend.service;

import com.vms.backend.dto.DriverRequest;
import com.vms.backend.dto.DriverResponse;
import com.vms.backend.dto.PageResponse;
import com.vms.backend.entity.Driver;
import com.vms.backend.entity.DriverStatus;
import com.vms.backend.exception.DriverAlreadyAssignedException;
import com.vms.backend.exception.DuplicateLicenseNumberException;
import com.vms.backend.exception.ResourceNotFoundException;
import com.vms.backend.repository.DriverRepository;
import com.vms.backend.repository.DriverSpecification;
import com.vms.backend.repository.VehicleRepository;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Set;

@Service
@Validated
public class DriverService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "fullName", "phone", "email", "licenseNumber", "licenseExpiryDate", "status", "id"
    );

    private final DriverRepository driverRepository;
    private final VehicleRepository vehicleRepository;

    public DriverService(DriverRepository driverRepository, VehicleRepository vehicleRepository) {
        this.driverRepository = driverRepository;
        this.vehicleRepository = vehicleRepository;
    }

    @Transactional
    public DriverResponse createDriver(@Valid DriverRequest request) {
        String licenseNumber = request.licenseNumber() != null ? request.licenseNumber().trim() : null;

        if (driverRepository.existsByLicenseNumber(licenseNumber)) {
            throw DuplicateLicenseNumberException.forLicenseNumber(licenseNumber);
        }

        String email = (request.email() != null && !request.email().isBlank()) ? request.email().trim() : null;

        Driver driver = new Driver();
        driver.setFullName(request.fullName() != null ? request.fullName().trim() : null);
        driver.setPhone(request.phone() != null ? request.phone().trim() : null);
        driver.setEmail(email);
        driver.setLicenseNumber(licenseNumber);
        driver.setLicenseExpiryDate(request.licenseExpiryDate());
        driver.setStatus(request.status());

        try {
            Driver savedDriver = driverRepository.save(driver);
            return DriverResponse.fromEntity(savedDriver);
        } catch (DataIntegrityViolationException ex) {
            throw DuplicateLicenseNumberException.forLicenseNumber(licenseNumber);
        }
    }

    @Transactional(readOnly = true)
    public DriverResponse getDriverById(Long id) {
        Driver driver = driverRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found with id: " + id));
        return DriverResponse.fromEntity(driver);
    }

    @Transactional(readOnly = true)
    public List<DriverResponse> getAllDrivers() {
        return driverRepository.findAll().stream()
                .map(DriverResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<DriverResponse> getDrivers(
            String q,
            String status,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        DriverStatus statusEnum = null;
        if (status != null && !status.trim().isEmpty()) {
            try {
                statusEnum = DriverStatus.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Invalid status: '" + status + "'. Allowed values: ACTIVE, INACTIVE");
            }
        }

        return getDrivers(q, statusEnum, sortBy, sortDir, page, size);
    }

    @Transactional(readOnly = true)
    public PageResponse<DriverResponse> getDrivers(
            String q,
            DriverStatus status,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        String effectiveSortBy = (sortBy == null || sortBy.trim().isEmpty()) ? "id" : sortBy.trim();
        if (!ALLOWED_SORT_FIELDS.contains(effectiveSortBy)) {
            throw new IllegalArgumentException("Invalid sortBy field: '" + sortBy + "'. Allowed values: " + String.join(", ", ALLOWED_SORT_FIELDS));
        }

        Sort.Direction direction;
        if (sortDir == null || sortDir.trim().isEmpty() || "asc".equalsIgnoreCase(sortDir.trim())) {
            direction = Sort.Direction.ASC;
        } else if ("desc".equalsIgnoreCase(sortDir.trim())) {
            direction = Sort.Direction.DESC;
        } else {
            throw new IllegalArgumentException("Invalid sortDir: '" + sortDir + "'. Allowed values: asc, desc");
        }

        if (page < 0) {
            throw new IllegalArgumentException("Page index must not be less than zero");
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("Page size must be between 1 and 100");
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, effectiveSortBy));
        Specification<Driver> spec = DriverSpecification.withFilter(q, status);
        Page<Driver> driverPage = driverRepository.findAll(spec, pageable);

        return PageResponse.fromPage(driverPage.map(DriverResponse::fromEntity));
    }

    @Transactional
    public DriverResponse updateDriver(Long id, @Valid DriverRequest request) {
        Driver driver = driverRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found with id: " + id));

        String newLicenseNumber = request.licenseNumber() != null ? request.licenseNumber().trim() : null;

        if (!driver.getLicenseNumber().equalsIgnoreCase(newLicenseNumber)
                && driverRepository.existsByLicenseNumber(newLicenseNumber)) {
            throw DuplicateLicenseNumberException.forLicenseNumber(newLicenseNumber);
        }

        String email = (request.email() != null && !request.email().isBlank()) ? request.email().trim() : null;

        driver.setFullName(request.fullName() != null ? request.fullName().trim() : null);
        driver.setPhone(request.phone() != null ? request.phone().trim() : null);
        driver.setEmail(email);
        driver.setLicenseNumber(newLicenseNumber);
        driver.setLicenseExpiryDate(request.licenseExpiryDate());
        driver.setStatus(request.status());

        try {
            Driver updatedDriver = driverRepository.save(driver);
            return DriverResponse.fromEntity(updatedDriver);
        } catch (DataIntegrityViolationException ex) {
            throw DuplicateLicenseNumberException.forLicenseNumber(newLicenseNumber);
        }
    }

    @Transactional
    public void deleteDriver(Long id) {
        if (!driverRepository.existsById(id)) {
            throw new ResourceNotFoundException("Driver not found with id: " + id);
        }

        if (vehicleRepository.existsByDriverId(id)) {
            throw new DriverAlreadyAssignedException("Cannot delete driver: driver is currently assigned to a vehicle");
        }

        driverRepository.deleteById(id);
    }
}
