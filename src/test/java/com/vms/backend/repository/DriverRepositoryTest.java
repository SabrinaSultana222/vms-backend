package com.vms.backend.repository;

import com.vms.backend.entity.Driver;
import com.vms.backend.entity.DriverStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class DriverRepositoryTest {

    @Autowired
    private DriverRepository driverRepository;

    @BeforeEach
    void setUp() {
        driverRepository.deleteAll();

        Driver d1 = new Driver("John Doe", "+1234567890", "john@example.com", "DL-1122", LocalDate.of(2028, 1, 1), DriverStatus.ACTIVE);
        Driver d2 = new Driver("Alice Smith", "+0987654321", "alice@example.com", "DL-3344", LocalDate.of(2027, 6, 1), DriverStatus.INACTIVE);
        Driver d3 = new Driver("Bob Jones", "+1122334455", null, "DL-5566", LocalDate.of(2029, 12, 31), DriverStatus.ACTIVE);

        driverRepository.save(d1);
        driverRepository.save(d2);
        driverRepository.save(d3);
    }

    @Test
    @DisplayName("search query q matches fullName partially and case-insensitively")
    void search_matchesFullName() {
        Specification<Driver> spec = DriverSpecification.withFilter("alice", null);
        Page<Driver> result = driverRepository.findAll(spec, PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getFullName()).isEqualTo("Alice Smith");
    }

    @Test
    @DisplayName("search query q matches phone partially")
    void search_matchesPhone() {
        Specification<Driver> spec = DriverSpecification.withFilter("0987", null);
        Page<Driver> result = driverRepository.findAll(spec, PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getFullName()).isEqualTo("Alice Smith");
    }

    @Test
    @DisplayName("search query q matches licenseNumber partially")
    void search_matchesLicenseNumber() {
        Specification<Driver> spec = DriverSpecification.withFilter("5566", null);
        Page<Driver> result = driverRepository.findAll(spec, PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getFullName()).isEqualTo("Bob Jones");
    }

    @Test
    @DisplayName("filters by status")
    void filter_byStatus() {
        Specification<Driver> spec = DriverSpecification.withFilter(null, DriverStatus.INACTIVE);
        Page<Driver> result = driverRepository.findAll(spec, PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getStatus()).isEqualTo(DriverStatus.INACTIVE);
    }

    @Test
    @DisplayName("existsByLicenseNumber returns true when license exists")
    void existsByLicenseNumber_returnsTrue() {
        assertThat(driverRepository.existsByLicenseNumber("DL-1122")).isTrue();
        assertThat(driverRepository.existsByLicenseNumber("DL-NONEXISTENT")).isFalse();
    }
}
