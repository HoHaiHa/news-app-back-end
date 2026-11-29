package com.newsapp.backend.repository;

import com.newsapp.backend.domain.ContentStatus;
import com.newsapp.backend.domain.NewsArticle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ArticleRepository extends JpaRepository<NewsArticle, Long> {
    Optional<NewsArticle> findBySlugAndStatus(String slug, ContentStatus status);
    @Query("select a from NewsArticle a where a.status = :status and :countryCode member of a.countryCodes and " +
            "((:locale = 'en' and a.englishSlug = :slug and a.englishTitle is not null) or " +
            "(:locale <> 'en' and a.slug = :slug))")
    Optional<NewsArticle> findPublicBySlugAndCountry(@Param("slug") String slug, @Param("status") ContentStatus status,
                                                     @Param("countryCode") String countryCode, @Param("locale") String locale);
    Optional<NewsArticle> findBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, Long id);
    boolean existsByEnglishSlugAndIdNot(String englishSlug, Long id);
    long countByCategory_Id(Long categoryId);
    long countByCategory_IdAndStatus(Long categoryId, ContentStatus status);
    long countByStatus(ContentStatus status);
    Page<NewsArticle> findByStatusAndCategory_SlugOrderByPublishedAtDesc(ContentStatus status, String categorySlug, Pageable pageable);
    Page<NewsArticle> findByStatusOrderByPublishedAtDesc(ContentStatus status, Pageable pageable);
    Page<NewsArticle> findAllByOrderByUpdatedAtDesc(Pageable pageable);
    Page<NewsArticle> findByStatusOrderByUpdatedAtDesc(ContentStatus status, Pageable pageable);
    List<NewsArticle> findTop12ByStatusAndFeaturedTrueOrderByPublishedAtDesc(ContentStatus status);
    List<NewsArticle> findTop8ByStatusOrderByViewCountDescPublishedAtDesc(ContentStatus status);
    Optional<NewsArticle> findFirstByStatusAndCategory_IdOrderByFeaturedDescPublishedAtDesc(ContentStatus status, Long categoryId);

    @Query("select a from NewsArticle a where a.status = :status and :countryCode member of a.countryCodes and " +
            "(:locale <> 'en' or a.englishTitle is not null) and " +
            "(:categorySlug is null or a.category.slug = :categorySlug) and " +
            "(:query is null or lower(a.title) like lower(concat('%', :query, '%')) or " +
            "lower(a.excerpt) like lower(concat('%', :query, '%')) or " +
            "lower(a.englishTitle) like lower(concat('%', :query, '%')) or " +
            "lower(a.englishExcerpt) like lower(concat('%', :query, '%')) or " +
            "lower(a.category.name) like lower(concat('%', :query, '%'))) " +
            "order by a.publishedAt desc")
    Page<NewsArticle> findPublicByCountry(@Param("status") ContentStatus status, @Param("countryCode") String countryCode,
                                         @Param("locale") String locale, @Param("categorySlug") String categorySlug,
                                         @Param("query") String query, Pageable pageable);

    @Query("select a from NewsArticle a where a.status = :status and (:categorySlug is null or a.category.slug = :categorySlug) and " +
            "(lower(a.title) like lower(concat('%', :query, '%')) or " +
            "lower(a.excerpt) like lower(concat('%', :query, '%')) or " +
            "lower(a.category.name) like lower(concat('%', :query, '%'))) " +
            "order by a.publishedAt desc")
    Page<NewsArticle> searchPublished(@Param("status") ContentStatus status, @Param("query") String query,
                                      @Param("categorySlug") String categorySlug, Pageable pageable);

    @Query("select a from NewsArticle a where a.status = :status and a.category.slug = :categorySlug and a.slug <> :slug order by a.publishedAt desc")
    List<NewsArticle> findRelated(@Param("status") ContentStatus status, @Param("categorySlug") String categorySlug, @Param("slug") String slug, Pageable pageable);
}
