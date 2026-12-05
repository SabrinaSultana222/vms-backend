package com.vms.backend.service;

import com.vms.backend.dto.VehicleDocumentResponse;
import com.vms.backend.entity.DocumentType;
import com.vms.backend.entity.ExpiryStatus;
import com.vms.backend.entity.Vehicle;
import com.vms.backend.entity.VehicleDocument;
import com.vms.backend.entity.VehicleStatus;
import com.vms.backend.exception.ResourceNotFoundException;
import com.vms.backend.repository.VehicleDocumentRepository;
import com.vms.backend.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.time.Instant;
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
class VehicleDocumentServiceTest {

    @Mock
    private VehicleDocumentRepository vehicleDocumentRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private DocumentStorageService documentStorageService;

    @InjectMocks
    private VehicleDocumentService vehicleDocumentService;

    private Vehicle sampleVehicle;

    @BeforeEach
    void setUp() {
        sampleVehicle = new Vehicle(1L, "DHK-11-2233", "Acme Corp", "Truck", "Volvo", "FH16", VehicleStatus.ACTIVE);
    }

    @Nested
    @DisplayName("Upload Document Tests")
    class UploadTests {

        @Test
        @DisplayName("uploads valid PDF document and computes VALID expiryStatus")
        void uploadDocument_validPdf_success() {
            MockMultipartFile file = new MockMultipartFile("file", "registration.pdf", "application/pdf", "pdf-content".getBytes());
            LocalDate expiryDate = LocalDate.now().plusDays(60);

            when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));
            when(documentStorageService.store(file, ".pdf")).thenReturn("random-uuid.pdf");
            when(vehicleDocumentRepository.save(any(VehicleDocument.class))).thenAnswer(inv -> {
                VehicleDocument d = inv.getArgument(0);
                d.setId(10L);
                return d;
            });

            VehicleDocumentResponse response = vehicleDocumentService.uploadDocument(
                    1L, DocumentType.REGISTRATION, expiryDate, file
            );

            assertThat(response.id()).isEqualTo(10L);
            assertThat(response.vehicleId()).isEqualTo(1L);
            assertThat(response.documentType()).isEqualTo(DocumentType.REGISTRATION);
            assertThat(response.expiryDate()).isEqualTo(expiryDate);
            assertThat(response.expiryStatus()).isEqualTo(ExpiryStatus.VALID);
            assertThat(response.originalFileName()).isEqualTo("registration.pdf");
            assertThat(response.contentType()).isEqualTo("application/pdf");
            assertThat(response.fileSize()).isEqualTo("pdf-content".getBytes().length);
            assertThat(response.uploadedAt()).isNotNull();
        }

        @Test
        @DisplayName("uploads valid JPG and PNG files and normalizes image/jpg to image/jpeg")
        void uploadDocument_validJpgAndPng_success() {
            MockMultipartFile jpgFile = new MockMultipartFile("file", "photo.jpeg", "image/jpg", "jpg".getBytes());
            when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));
            when(documentStorageService.store(jpgFile, ".jpg")).thenReturn("uuid-1.jpg");
            when(vehicleDocumentRepository.save(any(VehicleDocument.class))).thenAnswer(inv -> {
                VehicleDocument d = inv.getArgument(0);
                d.setId(11L);
                return d;
            });

            VehicleDocumentResponse jpgResp = vehicleDocumentService.uploadDocument(
                    1L, DocumentType.INSURANCE, LocalDate.now().plusDays(10), jpgFile
            );
            assertThat(jpgResp.contentType()).isEqualTo("image/jpeg");
            assertThat(jpgResp.expiryStatus()).isEqualTo(ExpiryStatus.EXPIRING_SOON);

            MockMultipartFile pngFile = new MockMultipartFile("file", "tax.png", "image/png", "png".getBytes());
            when(documentStorageService.store(pngFile, ".png")).thenReturn("uuid-2.png");

            VehicleDocumentResponse pngResp = vehicleDocumentService.uploadDocument(
                    1L, DocumentType.TAX_TOKEN, LocalDate.now().minusDays(2), pngFile
            );
            assertThat(pngResp.contentType()).isEqualTo("image/png");
            assertThat(pngResp.expiryStatus()).isEqualTo(ExpiryStatus.EXPIRED);
        }

        @Test
        @DisplayName("rejects empty file with IllegalArgumentException")
        void uploadDocument_emptyFile_throws400() {
            MockMultipartFile emptyFile = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);

            assertThatThrownBy(() -> vehicleDocumentService.uploadDocument(1L, DocumentType.OTHER, LocalDate.now().plusDays(5), emptyFile))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("empty");

            verify(documentStorageService, never()).store(any(), any());
        }

        @Test
        @DisplayName("rejects file larger than 5MB")
        void uploadDocument_oversizedFile_throws400() {
            byte[] oversized = new byte[(int) (VehicleDocumentService.MAX_FILE_SIZE_BYTES + 1)];
            MockMultipartFile bigFile = new MockMultipartFile("file", "big.pdf", "application/pdf", oversized);

            assertThatThrownBy(() -> vehicleDocumentService.uploadDocument(1L, DocumentType.OTHER, LocalDate.now().plusDays(5), bigFile))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("5MB");

            verify(documentStorageService, never()).store(any(), any());
        }

        @Test
        @DisplayName("rejects disallowed content types and mismatched file extensions")
        void uploadDocument_disallowedTypeOrExtension_throws400() {
            MockMultipartFile textFile = new MockMultipartFile("file", "notes.txt", "text/plain", "text".getBytes());
            assertThatThrownBy(() -> vehicleDocumentService.uploadDocument(1L, DocumentType.OTHER, LocalDate.now().plusDays(5), textFile))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Only PDF, JPG, and PNG");

            MockMultipartFile spoofedExe = new MockMultipartFile("file", "malware.exe", "application/pdf", "MZ".getBytes());
            assertThatThrownBy(() -> vehicleDocumentService.uploadDocument(1L, DocumentType.OTHER, LocalDate.now().plusDays(5), spoofedExe))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Only PDF, JPG, and PNG");

            verify(documentStorageService, never()).store(any(), any());
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when vehicle does not exist")
        void uploadDocument_unknownVehicle_throws404() {
            MockMultipartFile file = new MockMultipartFile("file", "doc.pdf", "application/pdf", "pdf".getBytes());
            when(vehicleRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> vehicleDocumentService.uploadDocument(99L, DocumentType.INSURANCE, LocalDate.now().plusDays(40), file))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("99");

            verify(documentStorageService, never()).store(any(), any());
        }

        @Test
        @DisplayName("cleans up stored file when database save fails")
        void uploadDocument_dbFailure_deletesStoredFile() {
            MockMultipartFile file = new MockMultipartFile("file", "doc.pdf", "application/pdf", "pdf".getBytes());
            when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));
            when(documentStorageService.store(file, ".pdf")).thenReturn("orphan-uuid.pdf");
            when(vehicleDocumentRepository.save(any(VehicleDocument.class))).thenThrow(new RuntimeException("DB error"));

            assertThatThrownBy(() -> vehicleDocumentService.uploadDocument(1L, DocumentType.INSURANCE, LocalDate.now().plusDays(40), file))
                    .isInstanceOf(RuntimeException.class);

            verify(documentStorageService).deleteIfExists("orphan-uuid.pdf");
        }
    }

    @Nested
    @DisplayName("List, Download, and Delete Document Tests")
    class QueryDownloadDeleteTests {

        @Test
        @DisplayName("getDocumentsByVehicleId returns documents with computed expiryStatus")
        void getDocumentsByVehicleId_success() {
            VehicleDocument doc1 = new VehicleDocument(
                    1L, sampleVehicle, DocumentType.REGISTRATION, LocalDate.now().minusDays(1),
                    "reg.pdf", "u1.pdf", "application/pdf", 100L, Instant.now()
            );
            VehicleDocument doc2 = new VehicleDocument(
                    2L, sampleVehicle, DocumentType.FITNESS_CERTIFICATE, LocalDate.now().plusDays(45),
                    "fit.png", "u2.png", "image/png", 200L, Instant.now()
            );

            when(vehicleRepository.existsById(1L)).thenReturn(true);
            when(vehicleDocumentRepository.findByVehicleIdOrderByUploadedAtDescIdDesc(1L)).thenReturn(List.of(doc1, doc2));

            List<VehicleDocumentResponse> results = vehicleDocumentService.getDocumentsByVehicleId(1L);

            assertThat(results).hasSize(2);
            assertThat(results.get(0).expiryStatus()).isEqualTo(ExpiryStatus.EXPIRED);
            assertThat(results.get(1).expiryStatus()).isEqualTo(ExpiryStatus.VALID);
        }

        @Test
        @DisplayName("getDocumentsByVehicleId throws ResourceNotFoundException when vehicle not found")
        void getDocumentsByVehicleId_unknownVehicle_throws404() {
            when(vehicleRepository.existsById(99L)).thenReturn(false);

            assertThatThrownBy(() -> vehicleDocumentService.getDocumentsByVehicleId(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("downloadDocument returns resource and metadata")
        void downloadDocument_success() {
            VehicleDocument doc = new VehicleDocument(
                    5L, sampleVehicle, DocumentType.INSURANCE, LocalDate.now().plusDays(45),
                    "policy.pdf", "uuid-policy.pdf", "application/pdf", 5L, Instant.now()
            );
            Resource resource = new ByteArrayResource("hello".getBytes());

            when(vehicleDocumentRepository.findById(5L)).thenReturn(Optional.of(doc));
            when(documentStorageService.loadAsResource("uuid-policy.pdf")).thenReturn(resource);

            VehicleDocumentService.DocumentDownload download = vehicleDocumentService.downloadDocument(5L);

            assertThat(download.originalFileName()).isEqualTo("policy.pdf");
            assertThat(download.contentType()).isEqualTo("application/pdf");
            assertThat(download.fileSize()).isEqualTo(5L);
            assertThat(download.resource()).isSameAs(resource);
        }

        @Test
        @DisplayName("downloadDocument throws ResourceNotFoundException when document not found")
        void downloadDocument_notFound_throws404() {
            when(vehicleDocumentRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> vehicleDocumentService.downloadDocument(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("deleteDocument removes database entity and stored file")
        void deleteDocument_success() {
            VehicleDocument doc = new VehicleDocument(
                    5L, sampleVehicle, DocumentType.INSURANCE, LocalDate.now().plusDays(45),
                    "policy.pdf", "uuid-policy.pdf", "application/pdf", 5L, Instant.now()
            );
            when(vehicleDocumentRepository.findById(5L)).thenReturn(Optional.of(doc));

            vehicleDocumentService.deleteDocument(5L);

            verify(vehicleDocumentRepository).delete(doc);
            verify(documentStorageService).deleteIfExists(eq("uuid-policy.pdf"));
        }

        @Test
        @DisplayName("deleteDocument throws ResourceNotFoundException when document not found")
        void deleteDocument_notFound_throws404() {
            when(vehicleDocumentRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> vehicleDocumentService.deleteDocument(99L))
                    .isInstanceOf(ResourceNotFoundException.class);

            verify(documentStorageService, never()).deleteIfExists(any());
        }
    }
}
