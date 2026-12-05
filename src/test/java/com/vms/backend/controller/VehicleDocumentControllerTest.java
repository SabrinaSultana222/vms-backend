package com.vms.backend.controller;

import com.vms.backend.config.SecurityConfig;
import com.vms.backend.config.StringToDocumentTypeConverter;
import com.vms.backend.config.WebConfig;
import com.vms.backend.dto.VehicleDocumentResponse;
import com.vms.backend.entity.DocumentType;
import com.vms.backend.entity.ExpiryStatus;
import com.vms.backend.exception.GlobalExceptionHandler;
import com.vms.backend.exception.ResourceNotFoundException;
import com.vms.backend.security.JwtAuthFilter;
import com.vms.backend.security.JwtService;
import com.vms.backend.service.VehicleDocumentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VehicleDocumentController.class)
@Import({
        GlobalExceptionHandler.class,
        SecurityConfig.class,
        WebConfig.class,
        JwtAuthFilter.class,
        StringToDocumentTypeConverter.class
})
class VehicleDocumentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VehicleDocumentService vehicleDocumentService;

    @MockitoBean
    private JwtService jwtService;

    private final VehicleDocumentResponse sampleResponse = new VehicleDocumentResponse(
            10L,
            1L,
            "DHK-11-2233",
            DocumentType.INSURANCE,
            LocalDate.now().plusDays(90),
            ExpiryStatus.VALID,
            "insurance.pdf",
            "application/pdf",
            1024L,
            Instant.parse("2026-05-01T10:00:00Z")
    );

    @Nested
    @DisplayName("POST /api/vehicles/{vehicleId}/documents")
    class UploadTests {

        @Test
        @DisplayName("returns 201 Created on valid multipart upload")
        void upload_success_returns201() throws Exception {
            MockMultipartFile file = new MockMultipartFile("file", "insurance.pdf", "application/pdf", "pdf-bytes".getBytes());
            when(vehicleDocumentService.uploadDocument(eq(1L), eq(DocumentType.INSURANCE), eq(LocalDate.of(2026, 12, 31)), any()))
                    .thenReturn(sampleResponse);

            mockMvc.perform(multipart("/api/vehicles/1/documents")
                            .file(file)
                            .param("documentType", "INSURANCE")
                            .param("expiryDate", "2026-12-31")
                            .with(user("admin@vms.test")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(10L))
                    .andExpect(jsonPath("$.vehicleId").value(1L))
                    .andExpect(jsonPath("$.documentType").value("INSURANCE"))
                    .andExpect(jsonPath("$.expiryStatus").value("VALID"))
                    .andExpect(jsonPath("$.originalFileName").value("insurance.pdf"))
                    .andExpect(jsonPath("$.contentType").value("application/pdf"));

            verify(vehicleDocumentService).uploadDocument(eq(1L), eq(DocumentType.INSURANCE), eq(LocalDate.of(2026, 12, 31)), any());
        }

        @Test
        @DisplayName("returns 400 Bad Request when file type or size validation fails")
        void upload_invalidFile_returns400() throws Exception {
            MockMultipartFile file = new MockMultipartFile("file", "notes.txt", "text/plain", "hello".getBytes());
            when(vehicleDocumentService.uploadDocument(eq(1L), eq(DocumentType.OTHER), eq(LocalDate.of(2026, 12, 31)), any()))
                    .thenThrow(new IllegalArgumentException("Invalid file type. Only PDF, JPG, and PNG files are allowed"));

            mockMvc.perform(multipart("/api/vehicles/1/documents")
                            .file(file)
                            .param("documentType", "OTHER")
                            .param("expiryDate", "2026-12-31")
                            .with(user("admin@vms.test")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.message").value(containsString("Only PDF, JPG, and PNG")));
        }

        @Test
        @DisplayName("returns 400 Bad Request when documentType enum is invalid")
        void upload_invalidDocumentType_returns400() throws Exception {
            MockMultipartFile file = new MockMultipartFile("file", "doc.pdf", "application/pdf", "pdf".getBytes());

            mockMvc.perform(multipart("/api/vehicles/1/documents")
                            .file(file)
                            .param("documentType", "PASSPORT")
                            .param("expiryDate", "2026-12-31")
                            .with(user("admin@vms.test")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.message").value(containsString("PASSPORT")));
        }

        @Test
        @DisplayName("returns 400 Bad Request when file part is missing")
        void upload_missingFile_returns400() throws Exception {
            mockMvc.perform(multipart("/api/vehicles/1/documents")
                            .param("documentType", "INSURANCE")
                            .param("expiryDate", "2026-12-31")
                            .with(user("admin@vms.test")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }

        @Test
        @DisplayName("returns 404 Not Found when vehicle does not exist")
        void upload_unknownVehicle_returns404() throws Exception {
            MockMultipartFile file = new MockMultipartFile("file", "doc.pdf", "application/pdf", "pdf".getBytes());
            when(vehicleDocumentService.uploadDocument(eq(99L), eq(DocumentType.INSURANCE), eq(LocalDate.of(2026, 12, 31)), any()))
                    .thenThrow(new ResourceNotFoundException("Vehicle not found with id: 99"));

            mockMvc.perform(multipart("/api/vehicles/99/documents")
                            .file(file)
                            .param("documentType", "INSURANCE")
                            .param("expiryDate", "2026-12-31")
                            .with(user("admin@vms.test")))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }

        @Test
        @DisplayName("returns 401 Unauthorized without token")
        void upload_unauthenticated_returns401() throws Exception {
            MockMultipartFile file = new MockMultipartFile("file", "doc.pdf", "application/pdf", "pdf".getBytes());

            mockMvc.perform(multipart("/api/vehicles/1/documents")
                            .file(file)
                            .param("documentType", "INSURANCE")
                            .param("expiryDate", "2026-12-31"))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("GET /api/vehicles/{vehicleId}/documents")
    class ListTests {

        @Test
        @DisplayName("returns 200 OK with documents and expiryStatus")
        void list_success_returns200() throws Exception {
            when(vehicleDocumentService.getDocumentsByVehicleId(1L)).thenReturn(List.of(sampleResponse));

            mockMvc.perform(get("/api/vehicles/1/documents")
                            .with(user("admin@vms.test")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].id").value(10L))
                    .andExpect(jsonPath("$[0].documentType").value("INSURANCE"))
                    .andExpect(jsonPath("$[0].expiryStatus").value("VALID"));

            verify(vehicleDocumentService).getDocumentsByVehicleId(1L);
        }

        @Test
        @DisplayName("returns 404 Not Found when vehicle does not exist")
        void list_unknownVehicle_returns404() throws Exception {
            when(vehicleDocumentService.getDocumentsByVehicleId(99L))
                    .thenThrow(new ResourceNotFoundException("Vehicle not found with id: 99"));

            mockMvc.perform(get("/api/vehicles/99/documents")
                            .with(user("admin@vms.test")))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }
    }

    @Nested
    @DisplayName("GET /api/documents/{id}/download")
    class DownloadTests {

        @Test
        @DisplayName("returns 200 OK with file bytes and attachment headers when authenticated with valid JWT")
        void download_withValidJwt_returns200() throws Exception {
            byte[] fileBytes = "pdf-binary-content".getBytes();
            VehicleDocumentService.DocumentDownload download = new VehicleDocumentService.DocumentDownload(
                    new ByteArrayResource(fileBytes),
                    "insurance.pdf",
                    "application/pdf",
                    fileBytes.length
            );
            when(jwtService.isTokenValid("valid-jwt")).thenReturn(true);
            when(jwtService.extractSubject("valid-jwt")).thenReturn("admin@vms.test");
            when(vehicleDocumentService.downloadDocument(10L)).thenReturn(download);

            mockMvc.perform(get("/api/documents/10/download")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer valid-jwt"))
                    .andExpect(status().isOk())
                    .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
                    .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("insurance.pdf")))
                    .andExpect(content().bytes(fileBytes));

            verify(vehicleDocumentService).downloadDocument(10L);
        }

        @Test
        @DisplayName("returns 401 Unauthorized when JWT is missing")
        void download_withoutJwt_returns401() throws Exception {
            mockMvc.perform(get("/api/documents/10/download"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401));
        }

        @Test
        @DisplayName("returns 404 Not Found when document does not exist")
        void download_notFound_returns404() throws Exception {
            when(vehicleDocumentService.downloadDocument(99L))
                    .thenThrow(new ResourceNotFoundException("Document not found with id: 99"));

            mockMvc.perform(get("/api/documents/99/download")
                            .with(user("admin@vms.test")))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }
    }

    @Nested
    @DisplayName("DELETE /api/documents/{id}")
    class DeleteTests {

        @Test
        @DisplayName("returns 204 No Content on success")
        void delete_success_returns204() throws Exception {
            doNothing().when(vehicleDocumentService).deleteDocument(10L);

            mockMvc.perform(delete("/api/documents/10")
                            .with(user("admin@vms.test")))
                    .andExpect(status().isNoContent());

            verify(vehicleDocumentService).deleteDocument(10L);
        }

        @Test
        @DisplayName("returns 404 Not Found when document does not exist")
        void delete_notFound_returns404() throws Exception {
            doThrow(new ResourceNotFoundException("Document not found with id: 99"))
                    .when(vehicleDocumentService).deleteDocument(99L);

            mockMvc.perform(delete("/api/documents/99")
                            .with(user("admin@vms.test")))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }

        @Test
        @DisplayName("returns 401 Unauthorized without token")
        void delete_unauthenticated_returns401() throws Exception {
            mockMvc.perform(delete("/api/documents/10"))
                    .andExpect(status().isUnauthorized());
        }
    }
}
