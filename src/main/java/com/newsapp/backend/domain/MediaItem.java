package com.newsapp.backend.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "media_items", indexes = {
        @Index(name = "idx_media_type_status", columnList = "media_type,status")
}, uniqueConstraints = @UniqueConstraint(name = "uk_media_type_slug", columnNames = {"media_type", "slug"}))
@Getter
@Setter
@NoArgsConstructor
public class MediaItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "media_type", nullable = false, length = 20)
    private MediaType type;

    @Column(nullable = false, length = 240)
    private String title;

    @Column(nullable = false, length = 240)
    private String slug;

    @Column(name = "image_url", length = 1200)
    private String imageUrl;

    @Column(name = "image_alt", length = 300)
    private String imageAlt;

    @Column(length = 2000)
    private String description;

    @Column(name = "media_url", length = 1500)
    private String mediaUrl;

    @Column(length = 20)
    private String duration;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ContentStatus status = ContentStatus.DRAFT;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "seo_title", length = 240)
    private String seoTitle;

    @Column(name = "seo_description", length = 320)
    private String seoDescription;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = updatedAt = now;
        if (status == ContentStatus.PUBLISHED && publishedAt == null) publishedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
        if (status == ContentStatus.PUBLISHED && publishedAt == null) publishedAt = updatedAt;
    }
}
