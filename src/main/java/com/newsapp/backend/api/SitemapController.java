package com.newsapp.backend.api;

import com.newsapp.backend.domain.ContentStatus;
import com.newsapp.backend.domain.MediaItem;
import com.newsapp.backend.repository.ArticleRepository;
import com.newsapp.backend.repository.CategoryRepository;
import com.newsapp.backend.repository.MediaItemRepository;
import com.newsapp.backend.repository.TopicRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@Tag(name = "SEO & Discovery", description = "Search engine sitemap and crawler discovery endpoints.")
public class SitemapController {
    private final ArticleRepository articles;
    private final CategoryRepository categories;
    private final TopicRepository topics;
    private final MediaItemRepository media;
    private final String publicUrl;
    public SitemapController(ArticleRepository articles, CategoryRepository categories, TopicRepository topics,
                             MediaItemRepository media, @Value("${app.public-url}") String publicUrl) {
        this.articles = articles; this.categories = categories; this.topics = topics; this.media = media; this.publicUrl = publicUrl.replaceAll("/$", "");
    }
    @GetMapping(value="/sitemap.xml", produces="application/xml")
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public String sitemap() {
        StringBuilder xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">");
        add(xml, "/vn", Instant.now());
        add(xml, "/us", Instant.now());
        List<com.newsapp.backend.domain.NewsArticle> published = articles.findByStatusOrderByPublishedAtDesc(
                ContentStatus.PUBLISHED, org.springframework.data.domain.PageRequest.of(0, 50000)).getContent();
        categories.findAllByActiveTrueOrderBySortOrderAsc().forEach(item -> {
            if (item.getCountryCodes().contains("VN")) add(xml, "/vn/" + item.getSlug(), item.getUpdatedAt());
            if (item.getCountryCodes().contains("US") && item.getEnglishSlug() != null)
                add(xml, "/us/" + item.getEnglishSlug(), item.getUpdatedAt());
        });
        published.forEach(item -> {
                    if (item.getCountryCodes().contains("VN"))
                        add(xml, "/vn/" + item.getCategory().getSlug() + "/" + item.getSlug(), item.getUpdatedAt());
                    if (item.getCountryCodes().contains("US") && item.getEnglishTitle() != null && !item.getEnglishTitle().isBlank()
                            && item.getEnglishSlug() != null && !item.getEnglishSlug().isBlank())
                        add(xml, "/us/" + item.getCategory().getEnglishSlug() + "/" + item.getEnglishSlug(), item.getUpdatedAt());
                });
        topics.findAllByActiveTrueOrderByTitleAsc().forEach(item -> {
            if (item.getCountryCodes().contains("VN")) add(xml, "/vn/topic/" + item.getSlug(), item.getUpdatedAt());
            if (item.getCountryCodes().contains("US") && item.getEnglishSlug() != null)
                add(xml, "/us/topic/" + item.getEnglishSlug(), item.getUpdatedAt());
        });
        for (var type : List.of(com.newsapp.backend.domain.MediaType.PHOTO, com.newsapp.backend.domain.MediaType.VIDEO, com.newsapp.backend.domain.MediaType.PODCAST)) {
            media.findAllByTypeAndStatusOrderByPublishedAtDesc(type, ContentStatus.PUBLISHED)
                    .forEach(item -> {
                        String path = "/" + switch (type) { case PHOTO -> "anh"; case VIDEO -> "video"; case PODCAST -> "podcast"; } + "/" + item.getSlug();
                        add(xml, "/vn" + path, item.getUpdatedAt());
                        add(xml, "/us" + path, item.getUpdatedAt());
                    });
        }
        return xml.append("</urlset>").toString();
    }
    @GetMapping(value="/robots.txt", produces="text/plain")
    public String robots() { return "User-agent: *\nDisallow: /admin\nDisallow: /api/admin/\nSitemap: " + publicUrl + "/sitemap.xml\n"; }
    private void add(StringBuilder xml, String path, Instant modified) {
        xml.append("<url><loc>").append(escape(publicUrl + path)).append("</loc>");
        if (modified != null) xml.append("<lastmod>").append(modified).append("</lastmod>");
        xml.append("</url>");
    }
    private String escape(String value) { return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;"); }
}
