package com.vms.backend.service;

import com.vms.backend.exception.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("store saves file with random UUID filename and never uses client filename")
    void store_usesRandomNameAndNeverClientName() throws Exception {
        DocumentStorageService storageService = new DocumentStorageService(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "../../client-secret-name.pdf",
                "application/pdf",
                "pdf-bytes".getBytes()
        );

        String storedFileName = storageService.store(file, ".pdf");

        assertThat(storedFileName).endsWith(".pdf");
        assertThat(storedFileName).doesNotContain("client-secret-name");
        assertThat(storedFileName).doesNotContain("..");

        Path storedPath = tempDir.resolve(storedFileName);
        assertThat(Files.exists(storedPath)).isTrue();
        assertThat(Files.readAllBytes(storedPath)).isEqualTo("pdf-bytes".getBytes());
    }

    @Test
    @DisplayName("loadAsResource returns readable resource for stored file")
    void loadAsResource_success() throws Exception {
        DocumentStorageService storageService = new DocumentStorageService(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile("file", "doc.png", "image/png", "png-data".getBytes());
        String storedFileName = storageService.store(file, ".png");

        Resource resource = storageService.loadAsResource(storedFileName);

        assertThat(resource.exists()).isTrue();
        assertThat(resource.isReadable()).isTrue();
        assertThat(resource.getContentAsByteArray()).isEqualTo("png-data".getBytes());
    }

    @Test
    @DisplayName("loadAsResource throws ResourceNotFoundException when file does not exist")
    void loadAsResource_missingFile_throwsNotFound() {
        DocumentStorageService storageService = new DocumentStorageService(tempDir.toString());

        assertThatThrownBy(() -> storageService.loadAsResource("missing.pdf"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("rejects path traversal in storedFileName")
    void resolve_pathTraversal_throwsIllegalArgumentException() {
        DocumentStorageService storageService = new DocumentStorageService(tempDir.toString());

        assertThatThrownBy(() -> storageService.loadAsResource("../outside.pdf"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("deleteIfExists removes stored file from disk")
    void deleteIfExists_removesFile() {
        DocumentStorageService storageService = new DocumentStorageService(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile("file", "doc.jpg", "image/jpeg", "jpg-data".getBytes());
        String storedFileName = storageService.store(file, ".jpg");

        assertThat(Files.exists(tempDir.resolve(storedFileName))).isTrue();
        storageService.deleteIfExists(storedFileName);
        assertThat(Files.exists(tempDir.resolve(storedFileName))).isFalse();
    }
}
