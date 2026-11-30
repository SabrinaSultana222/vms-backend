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
import com.vms.backend.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DriverServiceTest {

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @InjectMocks
    private DriverService driverService;

    private DriverRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleRequest = new DriverRequest(
                "John Doe",
                "+1234567890",
                "john@example.com",
                "DL-998877",
                LocalDate.of(2028, 12, 31),
                DriverStatus.ACTIVE
        );
    }

    @Nested
    @DisplayName("Create Driver Tests")
    class CreateDriverTests {

        @Test
        @DisplayName("createDriver successfully creates a driver when licenseNumber is unique")
        void createDriver_success() {
            when(driverRepository.existsByLicenseNumber("DL-998877")).thenReturn(false);

            Driver savedEntity = new Driver(
                    1L,
                    "John Doe",
                    "+1234567890",
                    "john@example.com",
                    "DL-998877",
                    LocalDate.of(2028, 12, 31),
                    DriverStatus.ACTIVE
            );
            when(driverRepository.save(any(Driver.class))).thenReturn(savedEntity);

            DriverResponse response = driverService.createDriver(sampleRequest);

            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getFullName()).isEqualTo("John Doe");
            assertThat(response.getPhone()).isEqualTo("+1234567890");
            assertThat(response.getEmail()).isEqualTo("john@example.com");
            assertThat(response.getLicenseNumber()).isEqualTo("DL-998877");
            assertThat(response.getLicenseExpiryDate()).isEqualTo(LocalDate.of(2028, 12, 31));
            assertThat(response.getStatus()).isEqualTo(DriverStatus.ACTIVE);

            verify(driverRepository).save(any(Driver.class));
        }

        @Test
        @DisplayName("createDriver throws DuplicateLicenseNumberException when licenseNumber already exists")
        void createDriver_duplicateLicense_throwsException() {
            when(driverRepository.existsByLicenseNumber("DL-998877")).thenReturn(true);

            assertThatThrownBy(() -> driverService.createDriver(sampleRequest))
                    .isInstanceOf(DuplicateLicenseNumberException.class)
                    .hasMessageContaining("DL-998877");

            verify(driverRepository, never()).save(any(Driver.class));
        }

        @Test
        @DisplayName("createDriver throws DuplicateLicenseNumberException on DataIntegrityViolationException")
        void createDriver_dataIntegrityViolation_throwsDuplicateException() {
            when(driverRepository.existsByLicenseNumber("DL-998877")).thenReturn(false);
            when(driverRepository.save(any(Driver.class)))
                    .thenThrow(new DataIntegrityViolationException("duplicate license key"));

            assertThatThrownBy(() -> driverService.createDriver(sampleRequest))
                    .isInstanceOf(DuplicateLicenseNumberException.class)
                    .hasMessageContaining("DL-998877");
        }

        @Test
        @DisplayName("createDriver sets email to null when blank or empty")
        void createDriver_blankEmail_setsNull() {
            DriverRequest requestNoEmail = new DriverRequest(
                    "Jane Doe",
                    "+0987654321",
                    "   ",
                    "DL-112233",
                    LocalDate.of(2027, 6, 30),
                    DriverStatus.ACTIVE
            );

            when(driverRepository.existsByLicenseNumber("DL-112233")).thenReturn(false);

            ArgumentCaptor<Driver> captor = ArgumentCaptor.forClass(Driver.class);
            when(driverRepository.save(captor.capture())).thenAnswer(inv -> {
                Driver d = inv.getArgument(0);
                d.setId(2L);
                return d;
            });

            DriverResponse response = driverService.createDriver(requestNoEmail);

            assertThat(response.getEmail()).isNull();
            assertThat(captor.getValue().getEmail()).isNull();
        }
    }

    @Nested
    @DisplayName("Get Driver By ID Tests")
    class GetDriverByIdTests {

        @Test
        @DisplayName("getDriverById returns driver when found")
        void getDriverById_found_returnsDriver() {
            Driver driver = new Driver(
                    1L,
                    "John Doe",
                    "+1234567890",
                    "john@example.com",
                    "DL-998877",
                    LocalDate.of(2028, 12, 31),
                    DriverStatus.ACTIVE
            );
            when(driverRepository.findById(1L)).thenReturn(Optional.of(driver));

            DriverResponse response = driverService.getDriverById(1L);

            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getLicenseNumber()).isEqualTo("DL-998877");
        }

        @Test
        @DisplayName("getDriverById throws ResourceNotFoundException when not found")
        void getDriverById_notFound_throws404() {
            when(driverRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> driverService.getDriverById(99L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Driver not found with id: 99");
        }
    }

    @Nested
    @DisplayName("Update Driver Tests")
    class UpdateDriverTests {

        @Test
        @DisplayName("updateDriver successfully updates driver details")
        void updateDriver_success() {
            Driver existing = new Driver(
                    1L,
                    "John Doe",
                    "+1234567890",
                    "john@example.com",
                    "DL-998877",
                    LocalDate.of(2028, 12, 31),
                    DriverStatus.ACTIVE
            );
            when(driverRepository.findById(1L)).thenReturn(Optional.of(existing));

            DriverRequest updateRequest = new DriverRequest(
                    "John Updated",
                    "+1112223333",
                    "john.updated@example.com",
                    "DL-998877",
                    LocalDate.of(2029, 5, 15),
                    DriverStatus.INACTIVE
            );

            when(driverRepository.save(any(Driver.class))).thenAnswer(inv -> inv.getArgument(0));

            DriverResponse response = driverService.updateDriver(1L, updateRequest);

            assertThat(response.getFullName()).isEqualTo("John Updated");
            assertThat(response.getPhone()).isEqualTo("+1112223333");
            assertThat(response.getEmail()).isEqualTo("john.updated@example.com");
            assertThat(response.getLicenseExpiryDate()).isEqualTo(LocalDate.of(2029, 5, 15));
            assertThat(response.getStatus()).isEqualTo(DriverStatus.INACTIVE);
        }

        @Test
        @DisplayName("updateDriver throws ResourceNotFoundException when driver not found")
        void updateDriver_notFound_throws404() {
            when(driverRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> driverService.updateDriver(99L, sampleRequest))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Driver not found with id: 99");
        }

        @Test
        @DisplayName("updateDriver throws DuplicateLicenseNumberException when new licenseNumber already exists on another driver")
        void updateDriver_duplicateLicense_throwsConflict() {
            Driver existing = new Driver(
                    1L,
                    "John Doe",
                    "+1234567890",
                    "john@example.com",
                    "DL-ORIGINAL",
                    LocalDate.of(2028, 12, 31),
                    DriverStatus.ACTIVE
            );
            when(driverRepository.findById(1L)).thenReturn(Optional.of(existing));

            DriverRequest requestWithNewLicense = new DriverRequest(
                    "John Doe",
                    "+1234567890",
                    "john@example.com",
                    "DL-TAKEN",
                    LocalDate.of(2028, 12, 31),
                    DriverStatus.ACTIVE
            );

            when(driverRepository.existsByLicenseNumber("DL-TAKEN")).thenReturn(true);

            assertThatThrownBy(() -> driverService.updateDriver(1L, requestWithNewLicense))
                    .isInstanceOf(DuplicateLicenseNumberException.class)
                    .hasMessageContaining("DL-TAKEN");

            verify(driverRepository, never()).save(any(Driver.class));
        }
    }

    @Nested
    @DisplayName("Delete Driver Tests (including delete-while-assigned)")
    class DeleteDriverTests {

        @Test
        @DisplayName("deleteDriver deletes driver when found and not assigned to any vehicle")
        void deleteDriver_success() {
            when(driverRepository.existsById(1L)).thenReturn(true);
            when(vehicleRepository.existsByDriverId(1L)).thenReturn(false);

            driverService.deleteDriver(1L);

            verify(driverRepository).deleteById(1L);
        }

        @Test
        @DisplayName("deleteDriver throws ResourceNotFoundException when driver not found")
        void deleteDriver_notFound_throws404() {
            when(driverRepository.existsById(99L)).thenReturn(false);

            assertThatThrownBy(() -> driverService.deleteDriver(99L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Driver not found with id: 99");

            verify(driverRepository, never()).deleteById(any());
        }

        @Test
        @DisplayName("deleteDriver throws DriverAlreadyAssignedException (409) when driver is assigned to a vehicle")
        void deleteDriver_assignedToVehicle_throwsConflict() {
            when(driverRepository.existsById(1L)).thenReturn(true);
            when(vehicleRepository.existsByDriverId(1L)).thenReturn(true);

            assertThatThrownBy(() -> driverService.deleteDriver(1L))
                    .isInstanceOf(DriverAlreadyAssignedException.class)
                    .hasMessageContaining("Cannot delete driver: driver is currently assigned to a vehicle");

            verify(driverRepository, never()).deleteById(any());
        }
    }

    @Nested
    @DisplayName("List and Search Driver Tests")
    class ListDriverTests {

        @Test
        @DisplayName("getDrivers returns paged drivers with default parameters")
        void getDrivers_defaults_success() {
            Driver d = new Driver(
                    1L,
                    "John Doe",
                    "+1234567890",
                    "john@example.com",
                    "DL-998877",
                    LocalDate.of(2028, 12, 31),
                    DriverStatus.ACTIVE
            );
            Page<Driver> page = new PageImpl<>(List.of(d), PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id")), 1);
            when(driverRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

            PageResponse<DriverResponse> result = driverService.getDrivers(null, (String) null, "id", "asc", 0, 10);

            assertThat(result.content()).hasSize(1);
            assertThat(result.totalElements()).isEqualTo(1);
            assertThat(result.content().get(0).getFullName()).isEqualTo("John Doe");
        }

        @Test
        @DisplayName("getDrivers validates sort whitelist and throws on invalid field")
        void getDrivers_invalidSortBy_throwsIllegalArgument() {
            assertThatThrownBy(() -> driverService.getDrivers(null, (String) null, "password", "asc", 0, 10))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid sortBy field: 'password'");
        }

        @Test
        @DisplayName("getDrivers throws on invalid sort direction")
        void getDrivers_invalidSortDir_throwsIllegalArgument() {
            assertThatThrownBy(() -> driverService.getDrivers(null, (String) null, "id", "diagonal", 0, 10))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid sortDir: 'diagonal'");
        }

        @Test
        @DisplayName("getDrivers throws on negative page index")
        void getDrivers_negativePage_throwsIllegalArgument() {
            assertThatThrownBy(() -> driverService.getDrivers(null, (String) null, "id", "asc", -1, 10))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Page index must not be less than zero");
        }

        @Test
        @DisplayName("getDrivers throws on invalid page size")
        void getDrivers_invalidPageSize_throwsIllegalArgument() {
            assertThatThrownBy(() -> driverService.getDrivers(null, (String) null, "id", "asc", 0, 0))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Page size must be between 1 and 100");

            assertThatThrownBy(() -> driverService.getDrivers(null, (String) null, "id", "asc", 0, 101))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Page size must be between 1 and 100");
        }

        @Test
        @DisplayName("getDrivers throws on invalid status string")
        void getDrivers_invalidStatus_throwsIllegalArgument() {
            assertThatThrownBy(() -> driverService.getDrivers(null, "INVALID_STATUS", "id", "asc", 0, 10))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid status: 'INVALID_STATUS'");
        }
    }
}
