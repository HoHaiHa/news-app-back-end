package com.newsapp.backend.api;

import com.newsapp.backend.service.ImageStorageException;
import com.newsapp.backend.service.ImageStorageService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/uploads")
@Tag(name = "Media Uploads", description = "Authenticated image upload endpoints for newsroom content.")
@SecurityRequirement(name = "bearerAuth")
public class AdminImageUploadController {
    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private final ImageStorageService imageStorageService;

    public AdminImageUploadController(ImageStorageService imageStorageService) {
        this.imageStorageService = imageStorageService;
    }

    @PostMapping(path = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> uploadImage(@RequestPart("file") MultipartFile file) {
        if (file.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The image file is empty.");
        if (file.getSize() > MAX_FILE_SIZE) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The image file must be 10 MB or smaller.");

        String extension = imageExtension(file);
        String key = UUID.randomUUID() + extension;
        try {
            return Map.of("url", imageStorageService.store(key, file.getBytes(), contentType(extension)));
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "The image could not be read.", exception);
        } catch (ImageStorageException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "The image could not be stored.", exception);
        }
    }

    private String imageExtension(MultipartFile file) {
        try {
            byte[] header = file.getInputStream().readNBytes(12);
            if (startsWith(header, 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)) return ".png";
            if (startsWith(header, 0xff, 0xd8, 0xff)) return ".jpg";
            if (header.length >= 6 && (new String(header, 0, 6).equals("GIF87a") || new String(header, 0, 6).equals("GIF89a"))) return ".gif";
            if (header.length >= 12 && new String(header, 0, 4).equals("RIFF") && new String(header, 8, 4).equals("WEBP")) return ".webp";
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The image file could not be read.", exception);
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use a PNG, JPEG, GIF, or WebP image.");
    }

    private String contentType(String extension) {
        return switch (extension) {
            case ".png" -> "image/png";
            case ".jpg" -> "image/jpeg";
            case ".gif" -> "image/gif";
            case ".webp" -> "image/webp";
            default -> throw new IllegalArgumentException("Unsupported image extension.");
        };
    }

    private boolean startsWith(byte[] value, int... prefix) {
        if (value.length < prefix.length) return false;
        for (int index = 0; index < prefix.length; index++) {
            if ((value[index] & 0xff) != prefix[index]) return false;
        }
        return true;
    }
}
