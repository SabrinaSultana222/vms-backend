package com.vms.backend.service;

import com.vms.backend.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class DocumentStorageService {

    private final Path uploadsRoot;

    public DocumentStorageService(@Value("${vms.uploads.dir:./uploads}") String uploadsDir) {
        this.uploadsRoot = Paths.get(uploadsDir).toAbsolutePath().normalize();
    }

    public String store(MultipartFile file, String extension) {
        String storedFileName = UUID.randomUUID() + extension;
        Path targetPath = resolveSafePath(storedFileName);

        try {
            Files.createDirectories(uploadsRoot);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
            return storedFileName;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded file", ex);
        }
    }

    public Resource loadAsResource(String storedFileName) {
        Path filePath = resolveSafePath(storedFileName);
        if (!Files.exists(filePath) || !Files.isReadable(filePath)) {
            throw new ResourceNotFoundException("Document file not found");
        }
        return new FileSystemResource(filePath);
    }

    public void deleteIfExists(String storedFileName) {
        if (storedFileName == null || storedFileName.isBlank()) {
            return;
        }
        Path filePath = resolveSafePath(storedFileName);
        try {
            Files.deleteIfExists(filePath);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to delete stored file: " + storedFileName, ex);
        }
    }

    public Path getUploadsRoot() {
        return uploadsRoot;
    }

    private Path resolveSafePath(String storedFileName) {
        if (storedFileName == null || storedFileName.isBlank()
                || storedFileName.contains("/") || storedFileName.contains("\\")) {
            throw new IllegalArgumentException("Invalid stored file name");
        }
        Path resolved = uploadsRoot.resolve(storedFileName).normalize();
        if (!resolved.startsWith(uploadsRoot)) {
            throw new IllegalArgumentException("Invalid file path outside upload directory");
        }
        return resolved;
    }
}
