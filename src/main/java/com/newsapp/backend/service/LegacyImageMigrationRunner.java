package com.newsapp.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.stream.Stream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@ConditionalOnProperty(name = "app.storage.r2.migrate-legacy", havingValue = "true")
public class LegacyImageMigrationRunner implements ApplicationRunner {
    private final R2ImageStorageService storage;
    private final JdbcTemplate jdbcTemplate;
    private final Path uploadDirectory;
    private final Path markerFile;

    public LegacyImageMigrationRunner(
            R2ImageStorageService storage,
            JdbcTemplate jdbcTemplate,
            @Value("${app.upload-dir:./uploads}") String uploadDirectory) {
        this.storage = storage;
        this.jdbcTemplate = jdbcTemplate;
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
        this.markerFile = Path.of("./data/.r2-legacy-image-migration-complete").toAbsolutePath().normalize();
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (Files.exists(markerFile)) return;
        try (Stream<Path> files = Files.list(uploadDirectory)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                String fileName = file.getFileName().toString();
                String contentType = contentType(fileName);
                String publicUrl = storage.store(fileName, Files.readAllBytes(file), contentType);
                replaceReferences(fileName, publicUrl);
            }
            Files.createDirectories(markerFile.getParent());
            Files.writeString(markerFile, "Migrated local image references to Cloudflare R2.\n");
        } catch (IOException exception) {
            throw new IllegalStateException("Could not migrate local images to Cloudflare R2.", exception);
        }
    }

    private void replaceReferences(String fileName, String publicUrl) {
        List<String> columns = List.of("cover_image", "content", "english_content");
        for (String column : columns) {
            replaceInColumn("articles", column, fileName, publicUrl);
        }
        replaceInColumn("topics", "image_url", fileName, publicUrl);
        replaceInColumn("media_items", "image_url", fileName, publicUrl);
    }

    private void replaceInColumn(String table, String column, String fileName, String publicUrl) {
        String sql = "SELECT id, " + column + " FROM " + table + " WHERE " + column + " LIKE ?";
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, "%" + fileName + "%");
        Pattern absoluteUpload = Pattern.compile("https?://[^\\s\\\"'<>]*?/uploads/" + Pattern.quote(fileName));
        String relativePath = "/uploads/" + fileName;
        for (Map<String, Object> row : rows) {
            String oldValue = (String) row.get(column);
            if (oldValue == null) continue;
            String newValue = absoluteUpload.matcher(oldValue).replaceAll(Matcher.quoteReplacement(publicUrl))
                    .replace(relativePath, publicUrl);
            if (!newValue.equals(oldValue)) {
                jdbcTemplate.update("UPDATE " + table + " SET " + column + " = ? WHERE id = ?",
                        newValue, row.get("id"));
            }
        }
    }
    private String contentType(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".webp")) return "image/webp";
        throw new IllegalStateException("Unsupported file in upload directory: " + fileName);
    }
}


