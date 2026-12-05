package com.vms.backend.service;

import com.vms.backend.dto.VehicleDocumentResponse;
import com.vms.backend.entity.DocumentType;
import com.vms.backend.entity.Vehicle;
import com.vms.backend.entity.VehicleDocument;
import com.vms.backend.exception.ResourceNotFoundException;
import com.vms.backend.repository.VehicleDocumentRepository;
import com.vms.backend.repository.VehicleRepository;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class VehicleDocumentService {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;

    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "application/pdf", ".pdf",
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/png", ".png"
    );

    private static final Map<String, Set<String>> ALLOWED_EXTENSIONS_BY_TYPE = Map.of(
            "application/pdf", Set.of("pdf"),
            "image/jpeg", Set.of("jpg", "jpeg"),
            "image/png", Set.of("png")
    );

    private final VehicleDocumentRepository vehicleDocumentRepository;
    private final VehicleRepository vehicleRepository;
    private final DocumentStorageService documentStorageService;

    public VehicleDocumentService(
            VehicleDocumentRepository vehicleDocumentRepository,
            VehicleRepository vehicleRepository,
            DocumentStorageService documentStorageService
    ) {
        this.vehicleDocumentRepository = vehicleDocumentRepository;
        this.vehicleRepository = vehicleRepository;
        this.documentStorageService = documentStorageService;
    }

    @Transactional
    public VehicleDocumentResponse uploadDocument(
            Long vehicleId,
            DocumentType documentType,
            LocalDate expiryDate,
            MultipartFile file
    ) {
        if (documentType == null) {
            throw new IllegalArgumentException("Document type is required");
        }
        if (expiryDate == null) {
            throw new IllegalArgumentException("Expiry date is required");
        }
        ValidatedFile validatedFile = validateFile(file);

        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + vehicleId));

        String storedFileName = documentStorageService.store(file, validatedFile.extension());

        VehicleDocument document = new VehicleDocument();
        document.setVehicle(vehicle);
        document.setDocumentType(documentType);
        document.setExpiryDate(expiryDate);
        document.setOriginalFileName(validatedFile.originalFileName());
        document.setStoredFileName(storedFileName);
        document.setContentType(validatedFile.normalizedContentType());
        document.setFileSize(file.getSize());
        document.setUploadedAt(Instant.now());

        try {
            VehicleDocument saved = vehicleDocumentRepository.save(document);
            return VehicleDocumentResponse.fromEntity(saved);
        } catch (RuntimeException ex) {
            documentStorageService.deleteIfExists(storedFileName);
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public List<VehicleDocumentResponse> getDocumentsByVehicleId(Long vehicleId) {
        if (!vehicleRepository.existsById(vehicleId)) {
            throw new ResourceNotFoundException("Vehicle not found with id: " + vehicleId);
        }
        return vehicleDocumentRepository.findByVehicleIdOrderByUploadedAtDescIdDesc(vehicleId).stream()
                .map(VehicleDocumentResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentDownload downloadDocument(Long documentId) {
        VehicleDocument document = vehicleDocumentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + documentId));

        Resource resource = documentStorageService.loadAsResource(document.getStoredFileName());
        return new DocumentDownload(
                resource,
                document.getOriginalFileName(),
                document.getContentType(),
                document.getFileSize()
        );
    }

    @Transactional
    public void deleteDocument(Long documentId) {
        VehicleDocument document = vehicleDocumentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + documentId));

        String storedFileName = document.getStoredFileName();
        vehicleDocumentRepository.delete(document);
        documentStorageService.deleteIfExists(storedFileName);
    }

    private ValidatedFile validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is required and must not be empty");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("File size must not exceed 5MB");
        }

        String normalizedContentType = normalizeContentType(file.getContentType());
        if (normalizedContentType == null || !ALLOWED_CONTENT_TYPES.containsKey(normalizedContentType)) {
            throw new IllegalArgumentException("Invalid file type. Only PDF, JPG, and PNG files are allowed");
        }

        String canonicalContentType = "image/jpg".equals(normalizedContentType) ? "image/jpeg" : normalizedContentType;
        String defaultExtension = ALLOWED_CONTENT_TYPES.get(canonicalContentType);
        String sanitizedOriginalName = sanitizeFileName(file.getOriginalFilename(), defaultExtension);

        String fileExtension = extractExtension(sanitizedOriginalName);
        if (fileExtension != null) {
            Set<String> allowedExtensions = ALLOWED_EXTENSIONS_BY_TYPE.get(canonicalContentType);
            if (!allowedExtensions.contains(fileExtension)) {
                throw new IllegalArgumentException("Invalid file extension. Only PDF, JPG, and PNG files are allowed");
            }
        }

        return new ValidatedFile(sanitizedOriginalName, canonicalContentType, defaultExtension);
    }

    private String normalizeContentType(String rawContentType) {
        if (rawContentType == null || rawContentType.isBlank()) {
            return null;
        }
        int semicolonIndex = rawContentType.indexOf(';');
        String baseType = semicolonIndex >= 0 ? rawContentType.substring(0, semicolonIndex) : rawContentType;
        return baseType.trim().toLowerCase(Locale.ROOT);
    }

    private String sanitizeFileName(String rawName, String defaultExtension) {
        if (rawName == null || rawName.isBlank()) {
            return "document" + defaultExtension;
        }
        String normalizedSlashes = rawName.replace('\\', '/');
        int lastSlash = normalizedSlashes.lastIndexOf('/');
        String baseName = (lastSlash >= 0 ? normalizedSlashes.substring(lastSlash + 1) : normalizedSlashes).trim();
        if (baseName.isEmpty() || ".".equals(baseName) || "..".equals(baseName)) {
            return "document" + defaultExtension;
        }
        return baseName;
    }

    private String extractExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return null;
        }
        return fileName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }

    private record ValidatedFile(String originalFileName, String normalizedContentType, String extension) {
    }

    public record DocumentDownload(
            Resource resource,
            String originalFileName,
            String contentType,
            long fileSize
    ) {
    }
}
