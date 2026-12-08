package com.careerconnect.util;

import com.careerconnect.exception.BadRequestException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

public final class FileValidationUtil {

    public static final long MAX_RESUME_SIZE_BYTES = 5L * 1024L * 1024L; // 5 MB

    private FileValidationUtil() {}

    public static void validatePdfResume(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select a PDF resume file to upload.");
        }
        if (file.getSize() > MAX_RESUME_SIZE_BYTES) {
            throw new BadRequestException("Resume file size exceeds the 5 MB limit.");
        }
        String original = file.getOriginalFilename();
        if (original == null || !original.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new BadRequestException("Only PDF (.pdf) resume files are allowed.");
        }
        String contentType = file.getContentType();
        if (contentType != null && !contentType.equalsIgnoreCase("application/pdf")
            && !contentType.equalsIgnoreCase("application/x-pdf")
            && !contentType.equalsIgnoreCase("application/octet-stream")) {
            throw new BadRequestException("Invalid file type. Please upload a valid PDF document.");
        }
        // Check %PDF- magic header
        try (InputStream is = file.getInputStream()) {
            byte[] header = new byte[5];
            int read = is.read(header);
            if (read < 5 || header[0] != '%' || header[1] != 'P' || header[2] != 'D' || header[3] != 'F' || header[4] != '-') {
                throw new BadRequestException("Uploaded file is not a valid PDF document.");
            }
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded file.");
        }
    }

    public static String sanitizeFilename(String filename) {
        if (filename == null) return "resume.pdf";
        String base = filename.replace("\\", "/");
        int idx = base.lastIndexOf('/');
        if (idx >= 0) base = base.substring(idx + 1);
        return base.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
