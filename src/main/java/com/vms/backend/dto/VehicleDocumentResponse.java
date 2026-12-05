package com.vms.backend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.vms.backend.entity.DocumentType;
import com.vms.backend.entity.ExpiryStatus;
import com.vms.backend.entity.VehicleDocument;

import java.time.Instant;
import java.time.LocalDate;

public record VehicleDocumentResponse(
        Long id,
        Long vehicleId,
        String vehicleNumber,
        DocumentType documentType,
        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate expiryDate,
        ExpiryStatus expiryStatus,
        String originalFileName,
        String contentType,
        Long fileSize,
        Instant uploadedAt
) {
    public static VehicleDocumentResponse fromEntity(VehicleDocument document) {
        if (document == null) {
            return null;
        }
        Long vehicleId = document.getVehicle() != null ? document.getVehicle().getId() : null;
        String vehicleNumber = document.getVehicle() != null ? document.getVehicle().getVehicleNumber() : null;
        return new VehicleDocumentResponse(
                document.getId(),
                vehicleId,
                vehicleNumber,
                document.getDocumentType(),
                document.getExpiryDate(),
                ExpiryStatus.compute(document.getExpiryDate()),
                document.getOriginalFileName(),
                document.getContentType(),
                document.getFileSize(),
                document.getUploadedAt()
        );
    }
}
