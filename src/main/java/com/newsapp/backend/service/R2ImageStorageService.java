package com.newsapp.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "r2")
public class R2ImageStorageService implements ImageStorageService {
    private final S3Client s3Client;
    private final String bucket;
    private final String publicBaseUrl;

    public R2ImageStorageService(
            S3Client s3Client,
            @Value("${app.storage.r2.bucket}") String bucket,
            @Value("${app.storage.r2.public-base-url}") String publicBaseUrl) {
        this.s3Client = s3Client;
        this.bucket = bucket;
        this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
    }

    @Override
    public String store(String key, byte[] content, String contentType) {
        try {
            s3Client.putObject(PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType(contentType)
                    .cacheControl("public, max-age=31536000, immutable")
                    .build(), RequestBody.fromBytes(content));
            return publicBaseUrl + "/" + key;
        } catch (S3Exception exception) {
            throw new ImageStorageException("R2 rejected the image upload.", exception);
        }
    }
}
