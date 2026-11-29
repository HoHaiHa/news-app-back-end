package com.newsapp.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = true)
public class LocalImageStorageService implements ImageStorageService {
    private final Path uploadDirectory;

    public LocalImageStorageService(@Value("${app.upload-dir:./uploads}") String uploadDirectory) {
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    @Override
    public String store(String key, byte[] content, String contentType) {
        Path destination = uploadDirectory.resolve(key).normalize();
        if (!destination.startsWith(uploadDirectory)) throw new ImageStorageException("Invalid image key.", null);
        try {
            Files.createDirectories(uploadDirectory);
            Files.write(destination, content);
            return "/uploads/" + key;
        } catch (IOException exception) {
            throw new ImageStorageException("The image could not be saved locally.", exception);
        }
    }
}
