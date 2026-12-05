package com.vms.backend.repository;

import com.vms.backend.entity.DocumentType;
import com.vms.backend.entity.Vehicle;
import com.vms.backend.entity.VehicleDocument;
import com.vms.backend.entity.VehicleStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class VehicleDocumentRepositoryTest {

    @Autowired
    private VehicleDocumentRepository vehicleDocumentRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    private Vehicle vehicle;

    @BeforeEach
    void setUp() {
        vehicleDocumentRepository.deleteAll();
        vehicleRepository.deleteAll();

        vehicle = vehicleRepository.save(
                new Vehicle("DHK-11-2233", "Acme Corp", "Truck", "Volvo", "FH16", VehicleStatus.ACTIVE)
        );
        Vehicle otherVehicle = vehicleRepository.save(
                new Vehicle("CTG-22-3344", "Acme Corp", "Van", "Ford", "Transit", VehicleStatus.ACTIVE)
        );

        vehicleDocumentRepository.save(new VehicleDocument(
                vehicle, DocumentType.REGISTRATION, LocalDate.now().plusDays(100),
                "reg.pdf", "uuid-1.pdf", "application/pdf", 100L, Instant.parse("2026-01-01T10:00:00Z")
        ));
        vehicleDocumentRepository.save(new VehicleDocument(
                vehicle, DocumentType.INSURANCE, LocalDate.now().plusDays(15),
                "ins.jpg", "uuid-2.jpg", "image/jpeg", 200L, Instant.parse("2026-02-01T10:00:00Z")
        ));
        vehicleDocumentRepository.save(new VehicleDocument(
                otherVehicle, DocumentType.TAX_TOKEN, LocalDate.now().minusDays(5),
                "tax.png", "uuid-3.png", "image/png", 300L, Instant.parse("2026-03-01T10:00:00Z")
        ));
    }

    @Test
    @DisplayName("findByVehicleIdOrderByUploadedAtDescIdDesc returns only documents for that vehicle newest first")
    void findByVehicleIdOrderByUploadedAtDescIdDesc_returnsMatchingDocuments() {
        List<VehicleDocument> docs = vehicleDocumentRepository.findByVehicleIdOrderByUploadedAtDescIdDesc(vehicle.getId());

        assertThat(docs).hasSize(2);
        assertThat(docs.get(0).getDocumentType()).isEqualTo(DocumentType.INSURANCE);
        assertThat(docs.get(1).getDocumentType()).isEqualTo(DocumentType.REGISTRATION);
    }

    @Test
    @DisplayName("countByExpiryDateBefore and countByExpiryDateBetween match expired and expiringSoon boundaries")
    void countExpiryBuckets_respectsInclusiveBoundaries() {
        LocalDate today = LocalDate.now();
        vehicleDocumentRepository.save(new VehicleDocument(
                vehicle, DocumentType.FITNESS_CERTIFICATE, today,
                "fit.pdf", "uuid-4.pdf", "application/pdf", 400L, Instant.parse("2026-03-02T10:00:00Z")
        ));
        vehicleDocumentRepository.save(new VehicleDocument(
                vehicle, DocumentType.OTHER, today.plusDays(30),
                "other.pdf", "uuid-5.pdf", "application/pdf", 500L, Instant.parse("2026-03-03T10:00:00Z")
        ));
        vehicleDocumentRepository.save(new VehicleDocument(
                vehicle, DocumentType.OTHER, today.plusDays(31),
                "other2.pdf", "uuid-6.pdf", "application/pdf", 600L, Instant.parse("2026-03-04T10:00:00Z")
        ));

        assertThat(vehicleDocumentRepository.countByExpiryDateBefore(today)).isEqualTo(1);
        assertThat(vehicleDocumentRepository.countByExpiryDateBetween(today, today.plusDays(30))).isEqualTo(3);

        vehicleDocumentRepository.deleteAll();
        assertThat(vehicleDocumentRepository.countByExpiryDateBefore(today)).isZero();
        assertThat(vehicleDocumentRepository.countByExpiryDateBetween(today, today.plusDays(30))).isZero();
    }
}
