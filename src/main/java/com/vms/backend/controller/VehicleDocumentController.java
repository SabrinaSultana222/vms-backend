package com.vms.backend.controller;

import com.vms.backend.dto.VehicleDocumentResponse;
import com.vms.backend.entity.DocumentType;
import com.vms.backend.service.VehicleDocumentService;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@RestController
public class VehicleDocumentController {

    private final VehicleDocumentService vehicleDocumentService;

    public VehicleDocumentController(VehicleDocumentService vehicleDocumentService) {
        this.vehicleDocumentService = vehicleDocumentService;
    }

    @PostMapping(value = "/api/vehicles/{vehicleId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VehicleDocumentResponse> uploadDocument(
            @PathVariable Long vehicleId,
            @RequestParam("documentType") DocumentType documentType,
            @RequestParam("expiryDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDate,
            @RequestParam("file") MultipartFile file
    ) {
        VehicleDocumentResponse response = vehicleDocumentService.uploadDocument(vehicleId, documentType, expiryDate, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/api/vehicles/{vehicleId}/documents")
    public ResponseEntity<List<VehicleDocumentResponse>> getDocumentsByVehicleId(@PathVariable Long vehicleId) {
        List<VehicleDocumentResponse> documents = vehicleDocumentService.getDocumentsByVehicleId(vehicleId);
        return ResponseEntity.ok(documents);
    }

    @GetMapping("/api/documents/{id}/download")
    public ResponseEntity<Resource> downloadDocument(@PathVariable Long id) {
        VehicleDocumentService.DocumentDownload download = vehicleDocumentService.downloadDocument(id);
        MediaType mediaType = MediaType.parseMediaType(download.contentType());
        ContentDisposition contentDisposition = ContentDisposition.attachment()
                .filename(download.originalFileName(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
                .contentLength(download.fileSize())
                .body(download.resource());
    }

    @DeleteMapping("/api/documents/{id}")
    public ResponseEntity<Void> deleteDocument(@PathVariable Long id) {
        vehicleDocumentService.deleteDocument(id);
        return ResponseEntity.noContent().build();
    }
}
