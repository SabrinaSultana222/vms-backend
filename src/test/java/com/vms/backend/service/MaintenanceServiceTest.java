package com.vms.backend.service;

import com.vms.backend.dto.MaintenanceRecordRequest;
import com.vms.backend.dto.MaintenanceRecordResponse;
import com.vms.backend.dto.PageResponse;
import com.vms.backend.entity.MaintenanceRecord;
import com.vms.backend.entity.Vehicle;
import com.vms.backend.entity.VehicleStatus;
import com.vms.backend.exception.ResourceNotFoundException;
import com.vms.backend.repository.MaintenanceRecordRepository;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaintenanceServiceTest {

    @Mock
    private MaintenanceRecordRepository maintenanceRecordRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @InjectMocks
    private MaintenanceService maintenanceService;

    private Vehicle sampleVehicle;
    private MaintenanceRecordRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleVehicle = new Vehicle(1L, "DHK-11-2233", "Acme Corp", "Truck", "Volvo", "FH16", VehicleStatus.ACTIVE);
        sampleRequest = new MaintenanceRecordRequest(
                LocalDate.of(2026, 5, 10),
                "  Oil Change  ",
                new BigDecimal("150.00"),
                "  Metro Garage  ",
                "  Synthetic 5W-30  "
        );
    }

    @Nested
    @DisplayName("Create Maintenance Record Tests")
    class CreateTests {

        @Test
        @DisplayName("creates and returns maintenance record when vehicle exists")
        void createMaintenanceRecord_success() {
            when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));
            when(maintenanceRecordRepository.save(any(MaintenanceRecord.class))).thenAnswer(inv -> {
                MaintenanceRecord r = inv.getArgument(0);
                r.setId(10L);
                return r;
            });

            MaintenanceRecordResponse response = maintenanceService.createMaintenanceRecord(1L, sampleRequest);

            assertThat(response.id()).isEqualTo(10L);
            assertThat(response.vehicleId()).isEqualTo(1L);
            assertThat(response.vehicleNumber()).isEqualTo("DHK-11-2233");
            assertThat(response.serviceDate()).isEqualTo(LocalDate.of(2026, 5, 10));
            assertThat(response.type()).isEqualTo("Oil Change");
            assertThat(response.cost()).isEqualByComparingTo("150.00");
            assertThat(response.workshopVendor()).isEqualTo("Metro Garage");
            assertThat(response.notes()).isEqualTo("Synthetic 5W-30");
        }

        @Test
        @DisplayName("sets blank notes to null")
        void createMaintenanceRecord_blankNotes_savedAsNull() {
            MaintenanceRecordRequest requestWithoutNotes = new MaintenanceRecordRequest(
                    LocalDate.of(2026, 5, 10),
                    "Brake Check",
                    BigDecimal.ZERO,
                    "Metro Garage",
                    "   "
            );
            when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));
            when(maintenanceRecordRepository.save(any(MaintenanceRecord.class))).thenAnswer(inv -> {
                MaintenanceRecord r = inv.getArgument(0);
                r.setId(11L);
                return r;
            });

            MaintenanceRecordResponse response = maintenanceService.createMaintenanceRecord(1L, requestWithoutNotes);

            assertThat(response.notes()).isNull();
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when vehicle does not exist")
        void createMaintenanceRecord_unknownVehicle_throws404() {
            when(vehicleRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> maintenanceService.createMaintenanceRecord(99L, sampleRequest))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("99");

            verify(maintenanceRecordRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Get Maintenance History Tests")
    class HistoryTests {

        @Test
        @DisplayName("returns paged maintenance records sorted newest serviceDate first")
        void getMaintenanceHistory_success() {
            MaintenanceRecord record = new MaintenanceRecord(
                    5L, sampleVehicle, LocalDate.of(2026, 5, 10), "Oil Change", new BigDecimal("150.00"), "Metro Garage", null
            );
            Pageable expectedPageable = PageRequest.of(0, 10, Sort.by(Sort.Order.desc("serviceDate"), Sort.Order.desc("id")));
            Page<MaintenanceRecord> page = new PageImpl<>(List.of(record), expectedPageable, 1);

            when(vehicleRepository.existsById(1L)).thenReturn(true);
            when(maintenanceRecordRepository.findByVehicleId(eq(1L), any(Pageable.class))).thenReturn(page);

            PageResponse<MaintenanceRecordResponse> response = maintenanceService.getMaintenanceHistory(1L, 0, 10);

            assertThat(response.content()).hasSize(1);
            assertThat(response.content().get(0).id()).isEqualTo(5L);
            assertThat(response.page()).isEqualTo(0);
            assertThat(response.size()).isEqualTo(10);
            assertThat(response.totalElements()).isEqualTo(1L);

            ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
            verify(maintenanceRecordRepository).findByVehicleId(eq(1L), pageableCaptor.capture());
            Pageable captured = pageableCaptor.getValue();
            assertThat(captured.getSort().getOrderFor("serviceDate").getDirection()).isEqualTo(Sort.Direction.DESC);
            assertThat(captured.getSort().getOrderFor("id").getDirection()).isEqualTo(Sort.Direction.DESC);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when vehicle does not exist")
        void getMaintenanceHistory_unknownVehicle_throws404() {
            when(vehicleRepository.existsById(99L)).thenReturn(false);

            assertThatThrownBy(() -> maintenanceService.getMaintenanceHistory(99L, 0, 10))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("99");
        }

        @Test
        @DisplayName("throws IllegalArgumentException when page is negative or size is out of range")
        void getMaintenanceHistory_invalidPagination_throws400() {
            assertThatThrownBy(() -> maintenanceService.getMaintenanceHistory(1L, -1, 10))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Page index");

            assertThatThrownBy(() -> maintenanceService.getMaintenanceHistory(1L, 0, 0))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Page size");

            assertThatThrownBy(() -> maintenanceService.getMaintenanceHistory(1L, 0, 101))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Page size");
        }
    }

    @Nested
    @DisplayName("Update Maintenance Record Tests")
    class UpdateTests {

        @Test
        @DisplayName("updates maintenance record when found")
        void updateMaintenanceRecord_success() {
            MaintenanceRecord existing = new MaintenanceRecord(
                    5L, sampleVehicle, LocalDate.of(2026, 4, 1), "Tire Check", new BigDecimal("50.00"), "Old Shop", "Old note"
            );
            when(maintenanceRecordRepository.findById(5L)).thenReturn(Optional.of(existing));
            when(maintenanceRecordRepository.save(any(MaintenanceRecord.class))).thenAnswer(inv -> inv.getArgument(0));

            MaintenanceRecordResponse response = maintenanceService.updateMaintenanceRecord(5L, sampleRequest);

            assertThat(response.id()).isEqualTo(5L);
            assertThat(response.serviceDate()).isEqualTo(LocalDate.of(2026, 5, 10));
            assertThat(response.type()).isEqualTo("Oil Change");
            assertThat(response.cost()).isEqualByComparingTo("150.00");
            assertThat(response.workshopVendor()).isEqualTo("Metro Garage");
            assertThat(response.notes()).isEqualTo("Synthetic 5W-30");
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when maintenance record does not exist")
        void updateMaintenanceRecord_notFound_throws404() {
            when(maintenanceRecordRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> maintenanceService.updateMaintenanceRecord(99L, sampleRequest))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("99");
        }
    }

    @Nested
    @DisplayName("Delete Maintenance Record Tests")
    class DeleteTests {

        @Test
        @DisplayName("deletes maintenance record when found")
        void deleteMaintenanceRecord_success() {
            when(maintenanceRecordRepository.existsById(5L)).thenReturn(true);

            maintenanceService.deleteMaintenanceRecord(5L);

            verify(maintenanceRecordRepository).deleteById(5L);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when maintenance record does not exist")
        void deleteMaintenanceRecord_notFound_throws404() {
            when(maintenanceRecordRepository.existsById(99L)).thenReturn(false);

            assertThatThrownBy(() -> maintenanceService.deleteMaintenanceRecord(99L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("99");

            verify(maintenanceRecordRepository, never()).deleteById(any());
        }
    }
}
