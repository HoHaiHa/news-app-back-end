package com.newsapp.backend.api;

import com.newsapp.backend.api.dto.ApiDtos.*;
import com.newsapp.backend.domain.MediaType;
import com.newsapp.backend.service.ContentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
@Tag(name = "Public Content", description = "Public news, category, topic, media, and SEO endpoints.")
public class PublicContentController {
    private final ContentService content;
    public PublicContentController(ContentService content) { this.content = content; }

    @GetMapping("/home") public HomeDto home(@RequestParam(defaultValue = "VN") String country) { return content.home(country); }
    @GetMapping("/categories") public List<CategoryDto> categories(@RequestParam(defaultValue = "VN") String country) { return content.categoryList(country); }
    @GetMapping("/categories/{slug}") public CategoryDto category(@PathVariable String slug,
            @RequestParam(defaultValue = "VN") String country) { return content.category(slug, country); }
    @GetMapping("/articles") public PagedResponse<ArticleCardDto> articles(
            @RequestParam(required = false) String category, @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "VN") String country,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return content.publicArticles(category, q, country, page, size);
    }
    @GetMapping("/articles/{slug}") public ArticleDto article(@PathVariable String slug,
            @RequestParam(defaultValue = "VN") String country) { return content.publicArticle(slug, country); }
    @GetMapping("/topics") public List<TopicDto> topics(@RequestParam(defaultValue = "VN") String country) { return content.publicTopics(country); }
    @GetMapping("/topics/{slug}") public TopicDto topic(@PathVariable String slug,
            @RequestParam(defaultValue = "VN") String country) { return content.publicTopic(slug, country); }
    @GetMapping("/media/{type}") public PagedResponse<MediaDto> media(@PathVariable MediaType type,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return content.publicMedia(type, page, size);
    }
    @GetMapping("/media/{type}/{slug}") public MediaDto mediaItem(@PathVariable MediaType type, @PathVariable String slug) {
        return content.publicMediaItem(type, slug);
    }
    @GetMapping("/seo") public Map<String, String> seo() { return content.publicSeoSettings(); }
}
