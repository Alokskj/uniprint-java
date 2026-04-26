package com.uniprint.service;

import com.uniprint.dto.FileUploadResponse;
import com.uniprint.exception.ApiException;
import com.uniprint.util.PdfPageCountExtractor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;

/**
 * File upload service handling file storage and validation
 * Maps to TypeScript multer.middleware.ts
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FileUploadService {

    private final PdfPageCountExtractor pdfPageCountExtractor;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    private static final List<String> ALLOWED_MIME_TYPES = Arrays.asList(
            "image/png",
            "image/jpeg",
            "application/pdf"
    );

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024; // 5MB

    /**
     * Upload a file
     * @param file Multipart file to upload
     * @param baseUrl Base URL of the server
     * @param protocol Protocol (http/https)
     * @return File upload response with file details
     */
    public FileUploadResponse uploadFile(MultipartFile file, String baseUrl, String protocol) {
        // Validate file
        validateFile(file);

        try {
            // Create upload directory if it doesn't exist
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Generate unique filename
            String originalFilename = file.getOriginalFilename();
            String filename = System.currentTimeMillis() + "-" + originalFilename;
            Path filePath = uploadPath.resolve(filename);

            // Save file
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            // Get page count if PDF
            Integer pageCount = null;
            if ("application/pdf".equalsIgnoreCase(file.getContentType())) {
                try {
                    pageCount = pdfPageCountExtractor.getPageCount(file.getBytes());
                } catch (Exception e) {
                    log.warn("Could not get page count for PDF", e);
                }
            }

            // Build file URL
            String fileUrl = protocol + "://" + baseUrl + "/uploads/" + filename;

            return FileUploadResponse.builder()
                    .filename(filename)
                    .path(filePath.toString())
                    .fileUrl(fileUrl)
                    .pageCount(pageCount)
                    .build();

        } catch (IOException e) {
            log.error("Failed to upload file", e);
            throw ApiException.internal("Failed to upload file: " + e.getMessage());
        }
    }

    /**
     * Validate uploaded file
     * @param file File to validate
     */
    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("File is required");
        }

        // Check file size
        if (file.getSize() > MAX_FILE_SIZE) {
            throw ApiException.badRequest("File size exceeds maximum limit of 5MB");
        }

        // Check file type
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_MIME_TYPES.contains(contentType.toLowerCase())) {
            throw ApiException.badRequest("Invalid file type. Only PNG, JPEG, and PDF are allowed!");
        }
    }
}
