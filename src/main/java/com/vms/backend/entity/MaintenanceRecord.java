package com.vms.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "maintenance_records")
public class MaintenanceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @Column(name = "service_date", nullable = false)
    private LocalDate serviceDate;

    @Column(name = "type", nullable = false)
    private String type;

    @Column(name = "cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal cost;

    @Column(name = "workshop_vendor", nullable = false)
    private String workshopVendor;

    @Column(name = "notes", length = 1000)
    private String notes;

    public MaintenanceRecord() {
    }

    public MaintenanceRecord(
            Vehicle vehicle,
            LocalDate serviceDate,
            String type,
            BigDecimal cost,
            String workshopVendor,
            String notes
    ) {
        this.vehicle = vehicle;
        this.serviceDate = serviceDate;
        this.type = type;
        this.cost = cost;
        this.workshopVendor = workshopVendor;
        this.notes = notes;
    }

    public MaintenanceRecord(
            Long id,
            Vehicle vehicle,
            LocalDate serviceDate,
            String type,
            BigDecimal cost,
            String workshopVendor,
            String notes
    ) {
        this.id = id;
        this.vehicle = vehicle;
        this.serviceDate = serviceDate;
        this.type = type;
        this.cost = cost;
        this.workshopVendor = workshopVendor;
        this.notes = notes;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public void setVehicle(Vehicle vehicle) {
        this.vehicle = vehicle;
    }

    public LocalDate getServiceDate() {
        return serviceDate;
    }

    public void setServiceDate(LocalDate serviceDate) {
        this.serviceDate = serviceDate;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public BigDecimal getCost() {
        return cost;
    }

    public void setCost(BigDecimal cost) {
        this.cost = cost;
    }

    public String getWorkshopVendor() {
        return workshopVendor;
    }

    public void setWorkshopVendor(String workshopVendor) {
        this.workshopVendor = workshopVendor;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MaintenanceRecord that = (MaintenanceRecord) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
