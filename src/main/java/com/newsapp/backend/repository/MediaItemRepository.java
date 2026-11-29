package com.newsapp.backend.repository;

import com.newsapp.backend.domain.ContentStatus;
import com.newsapp.backend.domain.MediaItem;
import com.newsapp.backend.domain.MediaType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MediaItemRepository extends JpaRepository<MediaItem, Long> {
    Page<MediaItem> findByTypeAndStatusOrderByPublishedAtDesc(MediaType type, ContentStatus status, Pageable pageable);
    List<MediaItem> findAllByTypeAndStatusOrderByPublishedAtDesc(MediaType type, ContentStatus status);
    Optional<MediaItem> findBySlugAndTypeAndStatus(String slug, MediaType type, ContentStatus status);
    Optional<MediaItem> findBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, Long id);
    boolean existsBySlugAndTypeAndIdNot(String slug, MediaType type, Long id);
    long countByCategory_Id(Long categoryId);
    long countByStatus(ContentStatus status);
    Page<MediaItem> findAllByOrderByUpdatedAtDesc(Pageable pageable);
    Page<MediaItem> findAllByTypeOrderByUpdatedAtDesc(MediaType type, Pageable pageable);
}
