package com.newsapp.backend.api;

import com.newsapp.backend.api.dto.ApiDtos.*;
import com.newsapp.backend.domain.ContentStatus;
import com.newsapp.backend.domain.MediaType;
import com.newsapp.backend.service.ContentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin Content", description = "Authenticated newsroom APIs for articles, categories, topics, media, settings, and audit logs.")
@SecurityRequirement(name = "bearerAuth")
public class AdminContentController {
    private final ContentService content;
    public AdminContentController(ContentService content) { this.content = content; }
    private String actor(org.springframework.security.core.Authentication auth) { return auth.getName(); }
    private String ip(HttpServletRequest request) { return request.getRemoteAddr(); }

    @GetMapping("/dashboard") public DashboardDto dashboard() { return content.dashboard(); }
    @GetMapping("/articles") public PagedResponse<ArticleCardDto> articles(@RequestParam(required = false) ContentStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) { return content.adminArticles(status, page, size); }
    @GetMapping("/articles/{id}") public ArticleDto article(@PathVariable Long id) { return content.adminArticle(id); }
    @PostMapping("/articles") public ArticleDto createArticle(@Valid @RequestBody ArticleRequest body, org.springframework.security.core.Authentication auth, HttpServletRequest req) {
        return content.saveArticle(null, body, actor(auth), ip(req));
    }
    @PutMapping("/articles/{id}") public ArticleDto updateArticle(@PathVariable Long id, @Valid @RequestBody ArticleRequest body, org.springframework.security.core.Authentication auth, HttpServletRequest req) {
        return content.saveArticle(id, body, actor(auth), ip(req));
    }
    @Operation(operationId = "updateArticleStatus", summary = "Update an article's status",
            description = "Changes only the article status. Supported values are DRAFT, PUBLISHED, and ARCHIVED. " +
                    "Publishing an article sets its publication time when it has not been set yet.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Article status updated",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ArticleCardDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid status value or request body"),
            @ApiResponse(responseCode = "401", description = "Missing or expired JWT access token"),
            @ApiResponse(responseCode = "403", description = "Current user is not allowed to update articles"),
            @ApiResponse(responseCode = "404", description = "Article not found")
    })
    @PatchMapping("/articles/{id}/status") public ArticleCardDto updateArticleStatus(
            @Parameter(description = "ID of the article to update", example = "12", required = true) @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "The new article status", required = true,
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ArticleStatusRequest.class)))
            @Valid @RequestBody ArticleStatusRequest body, org.springframework.security.core.Authentication auth, HttpServletRequest req) {
        return content.updateArticleStatus(id, body.status(), actor(auth), ip(req));
    }
    @DeleteMapping("/articles/{id}") public void deleteArticle(@PathVariable Long id, org.springframework.security.core.Authentication auth, HttpServletRequest req) {
        content.deleteArticle(id, actor(auth), ip(req));
    }
    @GetMapping("/categories") public List<CategoryDto> categories() { return content.adminCategories(); }
    @PostMapping("/categories") public CategoryDto createCategory(@Valid @RequestBody CategoryRequest body, org.springframework.security.core.Authentication auth, HttpServletRequest req) {
        return content.saveCategory(null, body, actor(auth), ip(req));
    }
    @PutMapping("/categories/{id}") public CategoryDto updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest body, org.springframework.security.core.Authentication auth, HttpServletRequest req) {
        return content.saveCategory(id, body, actor(auth), ip(req));
    }
    @DeleteMapping("/categories/{id}") public void deleteCategory(@PathVariable Long id, org.springframework.security.core.Authentication auth, HttpServletRequest req) {
        content.deleteCategory(id, actor(auth), ip(req));
    }
    @GetMapping("/topics") public List<TopicDto> topics() { return content.adminTopics(); }
    @PostMapping("/topics") public TopicDto createTopic(@Valid @RequestBody TopicRequest body, org.springframework.security.core.Authentication auth, HttpServletRequest req) {
        return content.saveTopic(null, body, actor(auth), ip(req));
    }
    @PutMapping("/topics/{id}") public TopicDto updateTopic(@PathVariable Long id, @Valid @RequestBody TopicRequest body, org.springframework.security.core.Authentication auth, HttpServletRequest req) {
        return content.saveTopic(id, body, actor(auth), ip(req));
    }
    @DeleteMapping("/topics/{id}") public void deleteTopic(@PathVariable Long id, org.springframework.security.core.Authentication auth, HttpServletRequest req) {
        content.deleteTopic(id, actor(auth), ip(req));
    }
    @GetMapping("/media") public PagedResponse<MediaDto> media(@RequestParam(required = false) MediaType type,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) { return content.adminMedia(type, page, size); }
    @GetMapping("/media/{id}") public MediaDto mediaItem(@PathVariable Long id) { return content.adminMediaItem(id); }
    @PostMapping("/media") public MediaDto createMedia(@Valid @RequestBody MediaRequest body, org.springframework.security.core.Authentication auth, HttpServletRequest req) {
        return content.saveMedia(null, body, actor(auth), ip(req));
    }
    @PutMapping("/media/{id}") public MediaDto updateMedia(@PathVariable Long id, @Valid @RequestBody MediaRequest body, org.springframework.security.core.Authentication auth, HttpServletRequest req) {
        return content.saveMedia(id, body, actor(auth), ip(req));
    }
    @DeleteMapping("/media/{id}") public void deleteMedia(@PathVariable Long id, org.springframework.security.core.Authentication auth, HttpServletRequest req) {
        content.deleteMedia(id, actor(auth), ip(req));
    }
    @GetMapping("/settings") public Map<String, String> settings() { return content.allSettings(); }
    @PutMapping("/settings") public Map<String, String> updateSettings(@RequestBody SiteSettingsDto body, org.springframework.security.core.Authentication auth, HttpServletRequest req) {
        return content.updateSettings(body.values(), actor(auth), ip(req));
    }
    @GetMapping("/audit") public PagedResponse<AuditLogDto> audit(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) { return content.auditPage(page, size); }
}
