package com.newsapp.backend.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "articles", indexes = {
        @Index(name = "idx_articles_status_published", columnList = "status,published_at"),
        @Index(name = "idx_articles_category", columnList = "category_id")
})
@Getter
@Setter
@NoArgsConstructor
public class NewsArticle {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 240)
    private String title;

    @Column(nullable = false, unique = true, length = 240)
    private String slug;

    @Column(nullable = false, length = 900)
    private String excerpt;

    @Column(nullable = false, length = 20000)
    private String content;

    @Column(name = "cover_image", length = 1200)
    private String coverImage;

    @Column(name = "image_alt", length = 300)
    private String imageAlt;

    @Column(nullable = false, length = 140)
    private String author;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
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

    @Column(name = "seo_keywords", length = 600)
    private String seoKeywords;

    @Column(name = "english_title", length = 240)
    private String englishTitle;

    @Column(name = "english_slug", length = 240)
    private String englishSlug;

    @Column(name = "english_excerpt", length = 900)
    private String englishExcerpt;

    @Column(name = "english_content", length = 20000)
    private String englishContent;

    @Column(name = "english_seo_title", length = 240)
    private String englishSeoTitle;

    @Column(name = "english_seo_description", length = 320)
    private String englishSeoDescription;

    @Column(name = "english_seo_keywords", length = 600)
    private String englishSeoKeywords;

    @Column(name = "view_count", nullable = false)
    private long viewCount;

    @Column(nullable = false)
    private boolean featured;

    @ManyToMany(mappedBy = "articles", fetch = FetchType.LAZY)
    private Set<Topic> topics = new LinkedHashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "article_countries", joinColumns = @JoinColumn(name = "article_id"))
    @Column(name = "country_code", nullable = false, length = 2)
    private Set<String> countryCodes = new LinkedHashSet<>();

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
