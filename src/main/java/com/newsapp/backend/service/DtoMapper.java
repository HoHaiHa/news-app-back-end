package com.newsapp.backend.service;

import com.newsapp.backend.api.dto.ApiDtos.*;
import com.newsapp.backend.domain.*;

import java.util.List;

public final class DtoMapper {
    private DtoMapper() { }

    public static CategoryDto category(Category category, long articleCount) {
        return category(category, articleCount, "vi");
    }

    public static CategoryDto category(Category category, long articleCount, String locale) {
        return category(category, articleCount, "en".equalsIgnoreCase(locale));
    }

    public static ArticleCardDto articleCard(NewsArticle article) {
        return articleCard(article, "vi");
    }

    public static ArticleCardDto articleCard(NewsArticle article, String locale) {
        boolean english = "en".equalsIgnoreCase(locale) && article.getEnglishTitle() != null;
        return new ArticleCardDto(article.getId(), english ? article.getEnglishTitle() : article.getTitle(),
                english ? article.getEnglishSlug() : article.getSlug(),
                english ? article.getEnglishExcerpt() : article.getExcerpt(),
                article.getCoverImage(), article.getImageAlt(), article.getAuthor(),
                english ? englishCategoryName(article.getCategory()) : article.getCategory().getName(),
                english ? englishCategorySlug(article.getCategory()) : article.getCategory().getSlug(), article.getStatus(), article.getPublishedAt(), article.getUpdatedAt(),
                article.getViewCount(), article.isFeatured(),
                english ? article.getEnglishSeoTitle() : article.getSeoTitle(),
                english ? article.getEnglishSeoDescription() : article.getSeoDescription(),
                article.getCountryCodes().stream().sorted().toList());
    }

    public static ArticleDto article(NewsArticle article, List<ArticleCardDto> related) {
        return article(article, related, "vi");
    }

    public static ArticleDto article(NewsArticle article, List<ArticleCardDto> related, String locale) {
        boolean english = "en".equalsIgnoreCase(locale) && article.getEnglishTitle() != null;
        return new ArticleDto(article.getId(), english ? article.getEnglishTitle() : article.getTitle(),
                english ? article.getEnglishSlug() : article.getSlug(),
                english ? article.getEnglishExcerpt() : article.getExcerpt(),
                english ? article.getEnglishContent() : article.getContent(), article.getCoverImage(), article.getImageAlt(),
                article.getAuthor(), category(article.getCategory(), 0, english), article.getStatus(),
                article.getPublishedAt(), article.getCreatedAt(), article.getUpdatedAt(), article.getViewCount(),
                article.isFeatured(), english ? article.getEnglishSeoTitle() : article.getSeoTitle(),
                english ? article.getEnglishSeoDescription() : article.getSeoDescription(),
                english ? article.getEnglishSeoKeywords() : article.getSeoKeywords(),
                article.getTopics().stream().map(topic -> english && topic.getEnglishTitle() != null
                        ? topic.getEnglishTitle() : topic.getTitle()).sorted().toList(), related,
                article.getCountryCodes().stream().sorted().toList(), article.getEnglishTitle(), article.getEnglishSlug(),
                article.getEnglishExcerpt(), article.getEnglishContent(), article.getEnglishSeoTitle(),
                article.getEnglishSeoDescription(), article.getEnglishSeoKeywords());
    }

    private static CategoryDto category(Category category, long articleCount, boolean english) {
        return new CategoryDto(category.getId(), english ? englishCategoryName(category) : category.getName(),
                english ? englishCategorySlug(category) : category.getSlug(),
                english && category.getEnglishDescription() != null ? category.getEnglishDescription() : category.getDescription(),
                category.getSortOrder(), category.isActive(), articleCount,
                category.getCountryCodes().stream().sorted().toList(), category.getEnglishName(),
                category.getEnglishSlug(), category.getEnglishDescription());
    }

    private static String englishCategoryName(Category category) {
        if (category.getEnglishName() != null && !category.getEnglishName().isBlank()) return category.getEnglishName();
        return switch (category.getSlug()) {
            case "thoi-su" -> "News";
            case "the-gioi" -> "World";
            case "kinh-doanh" -> "Business";
            case "khoa-hoc-cong-nghe" -> "Technology";
            case "goc-nhin" -> "Opinion";
            case "bat-dong-san" -> "Real Estate";
            case "suc-khoe" -> "Health";
            case "giai-tri" -> "Entertainment";
            case "the-thao" -> "Sports";
            case "phap-luat" -> "Law";
            case "giao-duc" -> "Education";
            case "doi-song" -> "Life";
            case "oto-xe-may" -> "Cars";
            case "du-lich" -> "Travel";
            case "y-kien" -> "Commentary";
            case "tam-su" -> "Family";
            case "thu-gian" -> "Lifestyle";
            default -> category.getName();
        };
    }

    private static String englishCategorySlug(Category category) {
        return category.getEnglishSlug() == null || category.getEnglishSlug().isBlank()
                ? category.getSlug() : category.getEnglishSlug();
    }

    public static MediaDto media(MediaItem item) {
        return new MediaDto(item.getId(), item.getType(), item.getTitle(), item.getSlug(), item.getImageUrl(),
                item.getImageAlt(), item.getDescription(), item.getMediaUrl(), item.getDuration(),
                item.getCategory() == null ? null : item.getCategory().getId(),
                item.getCategory() == null ? null : item.getCategory().getName(),
                item.getCategory() == null ? null : item.getCategory().getSlug(), item.getStatus(),
                item.getPublishedAt(), item.getSeoTitle(), item.getSeoDescription());
    }

    public static TopicDto topic(Topic topic, List<ArticleCardDto> articleCards) {
        return topic(topic, articleCards, "vi");
    }

    public static TopicDto topic(Topic topic, List<ArticleCardDto> articleCards, String locale) {
        boolean english = "en".equalsIgnoreCase(locale);
        return new TopicDto(topic.getId(), english && topic.getEnglishTitle() != null ? topic.getEnglishTitle() : topic.getTitle(),
                english && topic.getEnglishSlug() != null ? topic.getEnglishSlug() : topic.getSlug(),
                english && topic.getEnglishDescription() != null ? topic.getEnglishDescription() : topic.getDescription(),
                topic.getImageUrl(), articleCards, topic.isActive(), topic.getCountryCodes().stream().sorted().toList(),
                topic.getEnglishTitle(), topic.getEnglishSlug(), topic.getEnglishDescription());
    }

    public static AdminUserDto adminUser(AdminUser user) {
        return new AdminUserDto(user.getId(), user.getEmail(), user.getFullName(), user.getRole(), user.isEnabled(), user.getCreatedAt());
    }

    public static AuditLogDto audit(AuditLog log) {
        return new AuditLogDto(log.getId(), log.getActorEmail(), log.getAction(), log.getResourceType(),
                log.getResourceId(), log.getDetails(), log.getIpAddress(), log.getCreatedAt());
    }
}
