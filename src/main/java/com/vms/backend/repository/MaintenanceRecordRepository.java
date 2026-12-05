package com.vms.backend.repository;

import com.vms.backend.entity.MaintenanceRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;

@Repository
public interface MaintenanceRecordRepository extends JpaRepository<MaintenanceRecord, Long> {

    @EntityGraph(attributePaths = {"vehicle"})
    Page<MaintenanceRecord> findByVehicleId(Long vehicleId, Pageable pageable);

    @Query("SELECT COALESCE(SUM(m.cost), 0) FROM MaintenanceRecord m")
    BigDecimal sumTotalCost();

    long countByServiceDateBetween(LocalDate startDate, LocalDate endDate);
}
