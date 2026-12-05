package com.vms.backend.repository;

import com.vms.backend.entity.VehicleDocument;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface VehicleDocumentRepository extends JpaRepository<VehicleDocument, Long> {

    @EntityGraph(attributePaths = {"vehicle"})
    List<VehicleDocument> findByVehicleIdOrderByUploadedAtDescIdDesc(Long vehicleId);

    long countByExpiryDateBefore(LocalDate date);

    long countByExpiryDateBetween(LocalDate startDate, LocalDate endDate);
}
