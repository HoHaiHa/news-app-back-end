package com.newsapp.backend.service;

import com.newsapp.backend.api.dto.ApiDtos.*;
import com.newsapp.backend.domain.*;
import com.newsapp.backend.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class ContentService {
    private final CategoryRepository categories;
    private final ArticleRepository articles;
    private final TopicRepository topics;
    private final MediaItemRepository media;
    private final SiteSettingRepository settings;
    private final AdminUserRepository users;
    private final AuditLogRepository auditLogs;

    public ContentService(CategoryRepository categories, ArticleRepository articles, TopicRepository topics,
                          MediaItemRepository media, SiteSettingRepository settings,
                          AdminUserRepository users, AuditLogRepository auditLogs) {
        this.categories = categories;
        this.articles = articles;
        this.topics = topics;
        this.media = media;
        this.settings = settings;
        this.users = users;
        this.auditLogs = auditLogs;
    }

    @Transactional(readOnly = true)
    public HomeDto home(String requestedCountry) {
        String country = normalizeCountry(requestedCountry);
        String locale = localeFor(country);
        List<NewsArticle> visible = articles.findPublicByCountry(ContentStatus.PUBLISHED, country, locale,
                null, null, PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "publishedAt"))).getContent();
        List<ArticleCardDto> latest = visible.stream().limit(8).map(article -> DtoMapper.articleCard(article, locale)).toList();
        List<ArticleCardDto> featured = visible.stream().filter(NewsArticle::isFeatured).limit(12)
                .map(article -> DtoMapper.articleCard(article, locale)).toList();
        List<ArticleCardDto> popular = visible.stream().sorted((left, right) -> Long.compare(right.getViewCount(), left.getViewCount()))
                .limit(8).map(article -> DtoMapper.articleCard(article, locale)).toList();
        ArticleCardDto lead = featured.stream().findFirst().orElseGet(() -> latest.stream().findFirst().orElse(null));
        List<CategoryDto> categoryList = categoryList(country);
        List<CategoryHighlightDto> categoryHighlights = categoryList.stream()
                .map(category -> new CategoryHighlightDto(category,
                        visible.stream().filter(article -> article.getCategory().getId().equals(category.id()))
                                .sorted((left, right) -> Boolean.compare(right.isFeatured(), left.isFeatured()))
                                .findFirst().map(article -> DtoMapper.articleCard(article, locale)).orElse(null)))
                .toList();
        return new HomeDto(categoryList, lead, latest, featured, popular, categoryHighlights);
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> categoryList(String requestedCountry) {
        String country = normalizeCountry(requestedCountry);
        String locale = localeFor(country);
        return categories.findAllByActiveTrueOrderBySortOrderAsc().stream()
                .filter(category -> category.getCountryCodes().contains(country))
                .map(category -> {
                    long count = articles.findPublicByCountry(ContentStatus.PUBLISHED, country, locale, category.getSlug(), null,
                            PageRequest.of(0, 1)).getTotalElements();
                    return DtoMapper.category(category, count, locale);
                }).toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<ArticleCardDto> publicArticles(String categorySlug, String query, String requestedCountry, int page, int size) {
        String country = normalizeCountry(requestedCountry);
        String locale = localeFor(country);
        Pageable pageable = pageRequest(page, size, "publishedAt");
        String normalizedCategory = categorySlug == null || categorySlug.isBlank() ? null : resolveCategorySlug(categorySlug, locale);
        String normalizedQuery = query == null || query.isBlank() ? null : query.trim();
        Page<NewsArticle> result = articles.findPublicByCountry(ContentStatus.PUBLISHED, country, locale,
                normalizedCategory, normalizedQuery, pageable);
        return PagedResponse.from(result, article -> DtoMapper.articleCard(article, locale));
    }

    @Transactional(readOnly = true)
    public CategoryDto category(String slug, String requestedCountry) {
        String country = normalizeCountry(requestedCountry);
        String locale = localeFor(country);
        Category category = categories.findAllByActiveTrueOrderBySortOrderAsc().stream()
                .filter(item -> item.getSlug().equals(slug) || ("en".equals(locale) && slug.equals(item.getEnglishSlug())))
                .filter(item -> item.getCountryCodes().contains(country))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found."));
        long count = articles.findPublicByCountry(ContentStatus.PUBLISHED, country, locale, category.getSlug(), null,
                PageRequest.of(0, 1)).getTotalElements();
        return DtoMapper.category(category, count, locale);
    }

    @Transactional
    public ArticleDto publicArticle(String slug, String requestedCountry) {
        String country = normalizeCountry(requestedCountry);
        String locale = localeFor(country);
        NewsArticle article = articles.findPublicBySlugAndCountry(slug, ContentStatus.PUBLISHED, country, locale)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article not found."));
        article.setViewCount(article.getViewCount() + 1);
        List<ArticleCardDto> related = articles.findPublicByCountry(ContentStatus.PUBLISHED, country, locale,
                        article.getCategory().getSlug(), null, PageRequest.of(0, 20))
                .getContent().stream().filter(item -> !item.getId().equals(article.getId())).limit(8)
                .map(item -> DtoMapper.articleCard(item, locale)).toList();
        return DtoMapper.article(article, related, locale);
    }

    private String resolveCategorySlug(String requestedSlug, String locale) {
        return categories.findAll().stream()
                .filter(category -> category.getSlug().equals(requestedSlug)
                        || ("en".equals(locale) && requestedSlug.equals(category.getEnglishSlug())))
                .map(Category::getSlug).findFirst().orElse(requestedSlug);
    }

    private String normalizeCountry(String requestedCountry) {
        String country = requestedCountry == null || requestedCountry.isBlank() ? "VN" : requestedCountry.trim().toUpperCase();
        if (!List.of("VN", "US").contains(country)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Country is not supported.");
        }
        return country;
    }

    private java.util.Set<String> normalizeTaxonomyCountries(List<String> requested, java.util.Set<String> current) {
        java.util.Set<String> normalized = requested == null
                ? (current.isEmpty() ? new java.util.LinkedHashSet<>(List.of("VN", "US")) : new java.util.LinkedHashSet<>(current))
                : requested.stream().filter(java.util.Objects::nonNull).map(code -> code.trim().toUpperCase())
                        .filter(code -> !code.isBlank()).collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
        if (normalized.isEmpty() || normalized.stream().anyMatch(code -> !List.of("VN", "US").contains(code))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select at least one supported country for the taxonomy item.");
        }
        return normalized;
    }

    private String localeFor(String country) { return "US".equals(country) ? "en" : "vi"; }

    @Transactional(readOnly = true)
    public List<TopicDto> publicTopics(String requestedCountry) {
        String country = normalizeCountry(requestedCountry);
        String locale = localeFor(country);
        return topics.findAllByActiveTrueOrderByTitleAsc().stream()
                .filter(topic -> topic.getCountryCodes().contains(country))
                .map(topic -> DtoMapper.topic(topic,
                topic.getArticles().stream().filter(article -> article.getStatus() == ContentStatus.PUBLISHED)
                        .filter(article -> article.getCountryCodes().contains(country))
                        .filter(article -> !"en".equals(locale) || article.getEnglishTitle() != null)
                        .sorted((left, right) -> right.getPublishedAt().compareTo(left.getPublishedAt()))
                        .map(article -> DtoMapper.articleCard(article, locale)).toList(), locale))
                .toList();
    }

    @Transactional(readOnly = true)
    public TopicDto publicTopic(String slug, String requestedCountry) {
        String country = normalizeCountry(requestedCountry);
        String locale = localeFor(country);
        Topic topic = topics.findAllByActiveTrueOrderByTitleAsc().stream()
                .filter(item -> item.getSlug().equals(slug) || ("en".equals(locale) && slug.equals(item.getEnglishSlug())))
                .filter(item -> item.getCountryCodes().contains(country))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Topic not found."));
        List<ArticleCardDto> topicArticles = topic.getArticles().stream()
                .filter(article -> article.getStatus() == ContentStatus.PUBLISHED)
                .filter(article -> article.getCountryCodes().contains(country))
                .filter(article -> !"en".equals(locale) || article.getEnglishTitle() != null)
                .sorted((left, right) -> right.getPublishedAt().compareTo(left.getPublishedAt()))
                .map(article -> DtoMapper.articleCard(article, locale)).toList();
        return DtoMapper.topic(topic, topicArticles, locale);
    }

    @Transactional(readOnly = true)
    public PagedResponse<MediaDto> publicMedia(MediaType type, int page, int size) {
        Page<MediaItem> result = media.findByTypeAndStatusOrderByPublishedAtDesc(type, ContentStatus.PUBLISHED,
                pageRequest(page, size, "publishedAt"));
        return PagedResponse.from(result, DtoMapper::media);
    }

    @Transactional(readOnly = true)
    public MediaDto publicMediaItem(MediaType type, String slug) {
        return media.findBySlugAndTypeAndStatus(slug, type, ContentStatus.PUBLISHED).map(DtoMapper::media)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Media item not found."));
    }

    @Transactional(readOnly = true)
    public Map<String, String> publicSeoSettings() {
        List<String> keys = List.of("site.name", "site.description", "seo.defaultTitle", "seo.defaultDescription", "seo.ogImage");
        return settings.findAllById(keys).stream().collect(java.util.stream.Collectors.toMap(SiteSetting::getKey,
                setting -> setting.getValue() == null ? "" : setting.getValue()));
    }

    @Transactional(readOnly = true)
    public DashboardDto dashboard() {
        long published = articles.countByStatus(ContentStatus.PUBLISHED);
        long drafts = articles.countByStatus(ContentStatus.DRAFT);
        List<ArticleCardDto> recent = articles.findAllByOrderByUpdatedAtDesc(PageRequest.of(0, 8))
                .map(DtoMapper::articleCard).getContent();
        List<ArticleCardDto> popular = articles.findTop8ByStatusOrderByViewCountDescPublishedAtDesc(ContentStatus.PUBLISHED)
                .stream().map(DtoMapper::articleCard).toList();
        return new DashboardDto(published, drafts, categories.count(), media.count(), topics.count(), users.count(), recent, popular);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ArticleCardDto> adminArticles(ContentStatus status, int page, int size) {
        Page<NewsArticle> result = status == null
                ? articles.findAllByOrderByUpdatedAtDesc(pageRequest(page, size, "updatedAt"))
                : articles.findByStatusOrderByUpdatedAtDesc(status, pageRequest(page, size, "updatedAt"));
        return PagedResponse.from(result, DtoMapper::articleCard);
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> adminCategories() {
        return categories.findAll(Sort.by(Sort.Direction.ASC, "sortOrder")).stream()
                .map(category -> DtoMapper.category(category, articles.countByCategory_Id(category.getId()))).toList();
    }

    @Transactional(readOnly = true)
    public ArticleDto adminArticle(Long id) {
        NewsArticle article = articles.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article not found."));
        return DtoMapper.article(article, List.of());
    }

    @Transactional
    public ArticleDto saveArticle(Long id, ArticleRequest request, String actor, String ip) {
        NewsArticle article = id == null ? new NewsArticle() : articles.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article not found."));
        String slug = normalizeSlug(request.slug());
        if (articles.findBySlug(slug).filter(existing -> !java.util.Objects.equals(existing.getId(), id)).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The article slug is already in use.");
        }
        List<String> countryCodes = request.countryCodes() == null
                ? (article.getCountryCodes().isEmpty() ? List.of("VN") : List.copyOf(article.getCountryCodes()))
                : request.countryCodes().stream().map(code -> code == null ? "" : code.trim().toUpperCase()).distinct().toList();
        if (countryCodes.isEmpty() || countryCodes.stream().anyMatch(code -> !List.of("VN", "US").contains(code))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select at least one supported country.");
        }
        String englishTitle = blankToNull(request.englishTitle());
        String englishSlug = blankToNull(request.englishSlug()) == null ? null : normalizeSlug(request.englishSlug());
        String englishExcerpt = blankToNull(request.englishExcerpt());
        String englishContent = blankToNull(request.englishContent());
        ContentStatus requestedStatus = request.status() == null ? ContentStatus.DRAFT : request.status();
        if (countryCodes.contains("US") && requestedStatus == ContentStatus.PUBLISHED
                && (englishTitle == null || englishSlug == null || englishExcerpt == null || englishContent == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Published US articles require a complete English translation.");
        }
        if (englishSlug != null && articles.existsByEnglishSlugAndIdNot(englishSlug, id == null ? -1L : id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The English article slug is already in use.");
        }
        Category category = categories.findById(request.categoryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "The category is invalid."));
        if (!category.isActive() || !category.getCountryCodes().containsAll(countryCodes)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The category is not available for every selected country.");
        }
        if (countryCodes.contains("US") && (blankToNull(category.getEnglishName()) == null || blankToNull(category.getEnglishSlug()) == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The selected category needs an English name and slug for US articles.");
        }
        article.setTitle(request.title().trim());
        article.setSlug(slug);
        article.setExcerpt(request.excerpt().trim());
        article.setContent(request.content().trim());
        article.setCoverImage(blankToNull(request.coverImage()));
        article.setImageAlt(blankToNull(request.imageAlt()));
        article.setAuthor(request.author().trim());
        article.setCategory(category);
        article.setCountryCodes(new java.util.LinkedHashSet<>(countryCodes));
        article.setEnglishTitle(englishTitle);
        article.setEnglishSlug(englishSlug);
        article.setEnglishExcerpt(englishExcerpt);
        article.setEnglishContent(englishContent);
        article.setEnglishSeoTitle(blankToNull(request.englishSeoTitle()));
        article.setEnglishSeoDescription(blankToNull(request.englishSeoDescription()));
        article.setEnglishSeoKeywords(blankToNull(request.englishSeoKeywords()));
        article.setStatus(requestedStatus);
        article.setFeatured(Boolean.TRUE.equals(request.featured()));
        article.setSeoTitle(blankToNull(request.seoTitle()));
        article.setSeoDescription(blankToNull(request.seoDescription()));
        article.setSeoKeywords(blankToNull(request.seoKeywords()));
        if (requestedStatus == ContentStatus.PUBLISHED && article.getPublishedAt() == null) article.setPublishedAt(Instant.now());
        article = articles.save(article);
        updateArticleTopics(article, request.topicIds(), countryCodes);
        articles.save(article);
        audit(actor, id == null ? "CREATE" : "UPDATE", "ARTICLE", article.getId(), article.getTitle(), ip);
        return DtoMapper.article(article, List.of());
    }

    @Transactional
    public ArticleCardDto updateArticleStatus(Long id, ContentStatus status, String actor, String ip) {
        NewsArticle article = articles.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article not found."));
        if (status == ContentStatus.PUBLISHED && article.getCountryCodes().contains("US")
                && (blankToNull(article.getEnglishTitle()) == null || blankToNull(article.getEnglishSlug()) == null
                || blankToNull(article.getEnglishExcerpt()) == null || blankToNull(article.getEnglishContent()) == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Published US articles require a complete English translation.");
        }
        ContentStatus previous = article.getStatus();
        article.setStatus(status);
        if (status == ContentStatus.PUBLISHED && article.getPublishedAt() == null) article.setPublishedAt(Instant.now());
        article = articles.save(article);
        audit(actor, "UPDATE_STATUS", "ARTICLE", article.getId(), previous + " -> " + status, ip);
        return DtoMapper.articleCard(article);
    }

    private void updateArticleTopics(NewsArticle article, List<Long> topicIds, List<String> countryCodes) {
        for (Topic existing : List.copyOf(article.getTopics())) {
            existing.getArticles().remove(article);
            topics.save(existing);
        }
        article.getTopics().clear();
        if (topicIds == null || topicIds.isEmpty()) return;
        List<Topic> selected = topics.findAllById(topicIds);
        if (selected.size() != topicIds.stream().distinct().count()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "One or more topics are invalid.");
        }
        for (Topic topic : selected) {
            if (!topic.isActive() || !topic.getCountryCodes().containsAll(countryCodes)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A selected topic is not available for every article country.");
            }
            topic.getArticles().add(article);
            article.getTopics().add(topic);
        }
        topics.saveAll(selected);
    }

    @Transactional
    public void deleteArticle(Long id, String actor, String ip) {
        NewsArticle article = articles.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article not found."));
        String title = article.getTitle();
        for (Topic topic : List.copyOf(article.getTopics())) {
            topic.getArticles().remove(article);
            topics.save(topic);
        }
        articles.delete(article);
        audit(actor, "DELETE", "ARTICLE", id, title, ip);
    }

    @Transactional(readOnly = true)
    public PagedResponse<MediaDto> adminMedia(MediaType type, int page, int size) {
        Page<MediaItem> result = type == null
                ? media.findAllByOrderByUpdatedAtDesc(pageRequest(page, size, "updatedAt"))
                : media.findAllByTypeOrderByUpdatedAtDesc(type, pageRequest(page, size, "updatedAt"));
        return PagedResponse.from(result, DtoMapper::media);
    }

    @Transactional(readOnly = true)
    public MediaDto adminMediaItem(Long id) {
        return media.findById(id).map(DtoMapper::media)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Media item not found."));
    }

    @Transactional
    public MediaDto saveMedia(Long id, MediaRequest request, String actor, String ip) {
        MediaItem item = id == null ? new MediaItem() : media.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Media item not found."));
        String slug = normalizeSlug(request.slug());
        if (media.existsBySlugAndTypeAndIdNot(slug, request.type(), id == null ? -1L : id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The media slug is already in use.");
        }
        item.setType(request.type());
        item.setSlug(slug);
        item.setTitle(request.title().trim());
        item.setImageUrl(blankToNull(request.imageUrl()));
        item.setImageAlt(blankToNull(request.imageAlt()));
        item.setDescription(blankToNull(request.description()));
        item.setMediaUrl(blankToNull(request.mediaUrl()));
        item.setDuration(blankToNull(request.duration()));
        item.setCategory(request.categoryId() == null ? null : categories.findById(request.categoryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "The category is invalid.")));
        item.setStatus(request.status() == null ? ContentStatus.DRAFT : request.status());
        item.setSeoTitle(blankToNull(request.seoTitle()));
        item.setSeoDescription(blankToNull(request.seoDescription()));
        if (item.getStatus() == ContentStatus.PUBLISHED && item.getPublishedAt() == null) item.setPublishedAt(Instant.now());
        item = media.save(item);
        audit(actor, id == null ? "CREATE" : "UPDATE", "MEDIA", item.getId(), item.getTitle(), ip);
        return DtoMapper.media(item);
    }

    @Transactional
    public void deleteMedia(Long id, String actor, String ip) {
        MediaItem item = media.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Media item not found."));
        String title = item.getTitle();
        media.delete(item);
        audit(actor, "DELETE", "MEDIA", id, title, ip);
    }

    @Transactional
    public CategoryDto saveCategory(Long id, CategoryRequest request, String actor, String ip) {
        Category category = id == null ? new Category() : categories.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found."));
        String slug = normalizeSlug(request.slug());
        if (categories.findBySlug(slug).filter(existing -> !java.util.Objects.equals(existing.getId(), id)).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The category slug is already in use.");
        }
        String englishSlug = blankToNull(request.englishSlug()) == null ? null : normalizeSlug(request.englishSlug());
        if (englishSlug != null && categories.existsByEnglishSlugAndIdNot(englishSlug, id == null ? -1L : id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The English category slug is already in use.");
        }
        category.setName(request.name().trim());
        category.setSlug(slug);
        category.setDescription(blankToNull(request.description()));
        category.setEnglishName(blankToNull(request.englishName()));
        category.setEnglishSlug(englishSlug);
        category.setEnglishDescription(blankToNull(request.englishDescription()));
        category.setCountryCodes(normalizeTaxonomyCountries(request.countryCodes(), category.getCountryCodes()));
        if (category.getCountryCodes().contains("US") && (category.getEnglishName() == null || category.getEnglishSlug() == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A category available in the US needs an English name and slug.");
        }
        if (request.sortOrder() != null) category.setSortOrder(Math.max(0, request.sortOrder()));
        if (request.active() != null) category.setActive(request.active());
        category = categories.save(category);
        audit(actor, id == null ? "CREATE" : "UPDATE", "CATEGORY", category.getId(), category.getName(), ip);
        return DtoMapper.category(category, articles.countByCategory_Id(category.getId()));
    }

    @Transactional
    public void deleteCategory(Long id, String actor, String ip) {
        Category category = categories.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found."));
        if (articles.countByCategory_Id(id) > 0 || media.countByCategory_Id(id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The category is used by articles or media. Deactivate it instead of deleting it.");
        }
        String name = category.getName();
        categories.delete(category);
        audit(actor, "DELETE", "CATEGORY", id, name, ip);
    }

    @Transactional
    public TopicDto saveTopic(Long id, TopicRequest request, String actor, String ip) {
        Topic topic = id == null ? new Topic() : topics.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Topic not found."));
        String slug = normalizeSlug(request.slug());
        if (topics.findBySlug(slug).filter(existing -> !java.util.Objects.equals(existing.getId(), id)).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The topic slug is already in use.");
        }
        String englishSlug = blankToNull(request.englishSlug()) == null ? null : normalizeSlug(request.englishSlug());
        if (englishSlug != null && topics.existsByEnglishSlugAndIdNot(englishSlug, id == null ? -1L : id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The English topic slug is already in use.");
        }
        topic.setTitle(request.title().trim());
        topic.setSlug(slug);
        topic.setDescription(blankToNull(request.description()));
        topic.setEnglishTitle(blankToNull(request.englishTitle()));
        topic.setEnglishSlug(englishSlug);
        topic.setEnglishDescription(blankToNull(request.englishDescription()));
        topic.setCountryCodes(normalizeTaxonomyCountries(request.countryCodes(), topic.getCountryCodes()));
        if (topic.getCountryCodes().contains("US") && (topic.getEnglishTitle() == null || topic.getEnglishSlug() == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A topic available in the US needs an English title and slug.");
        }
        topic.setImageUrl(blankToNull(request.imageUrl()));
        if (request.active() != null) topic.setActive(request.active());
        topic.getArticles().clear();
        if (request.articleIds() != null && !request.articleIds().isEmpty()) {
            List<NewsArticle> selected = articles.findAllById(request.articleIds());
            if (selected.size() != request.articleIds().stream().distinct().count()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "One or more articles are invalid.");
            }
            topic.getArticles().addAll(selected);
        }
        topic = topics.save(topic);
        audit(actor, id == null ? "CREATE" : "UPDATE", "TOPIC", topic.getId(), topic.getTitle(), ip);
        return DtoMapper.topic(topic, topic.getArticles().stream().map(DtoMapper::articleCard).toList());
    }

    @Transactional
    public void deleteTopic(Long id, String actor, String ip) {
        Topic topic = topics.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Topic not found."));
        String title = topic.getTitle();
        topic.getArticles().clear();
        topics.delete(topic);
        audit(actor, "DELETE", "TOPIC", id, title, ip);
    }

    @Transactional(readOnly = true)
    public List<TopicDto> adminTopics() {
        return topics.findAllByOrderByTitleAsc().stream().map(topic -> DtoMapper.topic(topic,
                topic.getArticles().stream().map(DtoMapper::articleCard).toList())).toList();
    }

    @Transactional
    public Map<String, String> updateSettings(Map<String, String> values, String actor, String ip) {
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String key = entry.getKey();
            if (!(key.startsWith("site.") || key.startsWith("seo."))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only site.* and seo.* settings may be updated.");
            }
            String value = entry.getValue() == null ? "" : entry.getValue().trim();
            if (value.length() > 4000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The setting value exceeds the maximum length.");
            SiteSetting setting = settings.findById(key).orElseGet(SiteSetting::new);
            setting.setKey(key);
            setting.setValue(value);
            settings.save(setting);
        }
        audit(actor, "UPDATE", "SITE_SETTINGS", "seo", "Updated site and SEO settings.", ip);
        return settings.findAll().stream().collect(java.util.stream.Collectors.toMap(SiteSetting::getKey,
                item -> item.getValue() == null ? "" : item.getValue()));
    }

    @Transactional(readOnly = true)
    public Map<String, String> allSettings() {
        return settings.findAll().stream().collect(java.util.stream.Collectors.toMap(SiteSetting::getKey,
                item -> item.getValue() == null ? "" : item.getValue()));
    }

    @Transactional(readOnly = true)
    public PagedResponse<AuditLogDto> auditPage(int page, int size) {
        return PagedResponse.from(auditLogs.findAll(PageRequest.of(safePage(page), safeSize(size), Sort.by(Sort.Direction.DESC, "createdAt"))), DtoMapper::audit);
    }

    public void audit(String actor, String action, String type, Object id, String details, String ip) {
        AuditLog entry = new AuditLog();
        entry.setActorEmail(actor);
        entry.setAction(action);
        entry.setResourceType(type);
        entry.setResourceId(id == null ? null : id.toString());
        entry.setDetails(details);
        entry.setIpAddress(ip);
        auditLogs.save(entry);
    }

    private String normalizeSlug(String value) {
        String slug = value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT);
        if (!slug.matches("[a-z0-9]+(?:-[a-z0-9]+)*")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A slug may contain only lowercase ASCII letters, digits, and hyphens.");
        }
        return slug;
    }

    private String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private int safePage(int page) { return Math.max(0, page); }
    private int safeSize(int size) { return Math.min(100, Math.max(1, size)); }
    private Pageable pageRequest(int page, int size, String sort) {
        return PageRequest.of(safePage(page), safeSize(size), Sort.by(Sort.Direction.DESC, sort));
    }
}
