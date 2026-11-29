package com.newsapp.backend.api.dto;

import com.newsapp.backend.domain.AdminRole;
import com.newsapp.backend.domain.ContentStatus;
import com.newsapp.backend.domain.MediaType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class ApiDtos {
    private ApiDtos() { }

    public record PagedResponse<T>(List<T> items, int page, int size, long totalElements, int totalPages) {
        public static <S, T> PagedResponse<T> from(Page<S> page, Function<S, T> mapper) {
            return new PagedResponse<>(page.getContent().stream().map(mapper).toList(), page.getNumber(),
                    page.getSize(), page.getTotalElements(), page.getTotalPages());
        }
    }

    public record CategoryDto(Long id, String name, String slug, String description, int sortOrder, boolean active,
                              long articleCount, List<String> countryCodes, String englishName,
                              String englishSlug, String englishDescription) { }
    public record CategoryRequest(@NotBlank @Size(max = 120) String name,
                                  @NotBlank @Size(max = 160) String slug,
                                  @Size(max = 700) String description,
                                  Integer sortOrder, Boolean active, List<String> countryCodes,
                                  @Size(max = 120) String englishName, @Size(max = 160) String englishSlug,
                                  @Size(max = 700) String englishDescription) { }

    public record ArticleCardDto(Long id, String title, String slug, String excerpt, String coverImage,
                                 String imageAlt, String author, String categoryName, String categorySlug,
                                 ContentStatus status, Instant publishedAt, Instant updatedAt,
                                 long viewCount, boolean featured, String seoTitle, String seoDescription,
                                 List<String> countryCodes) { }
    public record ArticleDto(Long id, String title, String slug, String excerpt, String content,
                             String coverImage, String imageAlt, String author, CategoryDto category,
                             ContentStatus status, Instant publishedAt, Instant createdAt, Instant updatedAt,
                             long viewCount, boolean featured, String seoTitle, String seoDescription,
                             String seoKeywords, List<String> topics, List<ArticleCardDto> relatedArticles,
                             List<String> countryCodes, String englishTitle, String englishSlug,
                             String englishExcerpt, String englishContent, String englishSeoTitle,
                             String englishSeoDescription, String englishSeoKeywords) { }
    public record ArticleRequest(@NotBlank @Size(max = 240) String title,
                                 @NotBlank @Size(max = 240) String slug,
                                 @NotBlank @Size(max = 900) String excerpt,
                                 @NotBlank @Size(max = 20000) String content,
                                 @Size(max = 1200) String coverImage,
                                 @Size(max = 300) String imageAlt,
                                 @NotBlank @Size(max = 140) String author,
                                 @NotNull Long categoryId,
                                 ContentStatus status,
                                 Boolean featured,
                                 @Size(max = 240) String seoTitle,
                                 @Size(max = 320) String seoDescription,
                                 @Size(max = 600) String seoKeywords,
                                 List<Long> topicIds,
                                 List<String> countryCodes,
                                 @Size(max = 240) String englishTitle,
                                 @Size(max = 240) String englishSlug,
                                 @Size(max = 900) String englishExcerpt,
                                 @Size(max = 20000) String englishContent,
                                 @Size(max = 240) String englishSeoTitle,
                                 @Size(max = 320) String englishSeoDescription,
                                 @Size(max = 600) String englishSeoKeywords) { }
    @Schema(description = "Request to change an article's publication status")
    public record ArticleStatusRequest(
            @NotNull @Schema(description = "Target status for the article", example = "PUBLISHED",
                    allowableValues = {"DRAFT", "PUBLISHED", "ARCHIVED"}) ContentStatus status) { }

    public record TopicDto(Long id, String title, String slug, String description, String imageUrl,
                           List<ArticleCardDto> articles, boolean active, List<String> countryCodes,
                           String englishTitle, String englishSlug, String englishDescription) { }
    public record TopicRequest(@NotBlank @Size(max = 180) String title,
                               @NotBlank @Size(max = 180) String slug,
                               @Size(max = 900) String description,
                               @Size(max = 1200) String imageUrl,
                               List<Long> articleIds, Boolean active, List<String> countryCodes,
                               @Size(max = 180) String englishTitle, @Size(max = 180) String englishSlug,
                               @Size(max = 900) String englishDescription) { }

    public record MediaDto(Long id, MediaType type, String title, String slug, String imageUrl,
                           String imageAlt, String description, String mediaUrl, String duration,
                           Long categoryId, String categoryName, String categorySlug, ContentStatus status,
                           Instant publishedAt, String seoTitle, String seoDescription) { }
    public record MediaRequest(@NotNull MediaType type,
                               @NotBlank @Size(max = 240) String title,
                               @NotBlank @Size(max = 240) String slug,
                               @Size(max = 1200) String imageUrl,
                               @Size(max = 300) String imageAlt,
                               @Size(max = 2000) String description,
                               @Size(max = 1500) String mediaUrl,
                               @Size(max = 20) String duration,
                               Long categoryId,
                               ContentStatus status,
                               @Size(max = 240) String seoTitle,
                               @Size(max = 320) String seoDescription) { }

    public record LoginRequest(@NotBlank @Email @Size(max = 240) String email,
                               @NotBlank @Size(max = 200) String password) { }
    public record AuthUserDto(Long id, String email, String fullName, AdminRole role) { }
    public record AdminUserDto(Long id, String email, String fullName, AdminRole role, boolean enabled, Instant createdAt) { }
    public record AuthResponse(String accessToken, String tokenType, Instant expiresAt, AuthUserDto user) { }
    public record CreateUserRequest(@NotBlank @Email @Size(max = 240) String email,
                                    @NotBlank @Size(max = 160) String fullName,
                                    @NotBlank @Size(min = 12, max = 200) String password,
                                    @NotNull AdminRole role, Boolean enabled) { }
    public record UpdateUserRequest(@NotBlank @Size(max = 160) String fullName,
                                    @NotNull AdminRole role, Boolean enabled) { }
    public record ChangePasswordRequest(@NotBlank @Size(min = 12, max = 200) String currentPassword,
                                        @NotBlank @Size(min = 12, max = 200) String newPassword) { }

    public record SiteSettingsDto(Map<String, String> values) { }
    public record AuditLogDto(Long id, String actorEmail, String action, String resourceType,
                              String resourceId, String details, String ipAddress, Instant createdAt) { }
    public record DashboardDto(long publishedArticles, long drafts, long categories, long mediaItems,
                               long topics, long users, List<ArticleCardDto> recentArticles,
                               List<ArticleCardDto> popularArticles) { }
    public record CategoryHighlightDto(CategoryDto category, ArticleCardDto story) { }
    public record HomeDto(List<CategoryDto> categories, ArticleCardDto lead,
                          List<ArticleCardDto> latest, List<ArticleCardDto> featured,
                          List<ArticleCardDto> popular, List<CategoryHighlightDto> categoryHighlights) { }
}
