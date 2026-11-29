package com.newsapp.backend.service;

public interface ImageStorageService {
    String store(String key, byte[] content, String contentType);
}
