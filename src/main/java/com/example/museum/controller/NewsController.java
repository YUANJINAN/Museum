package com.example.museum.controller;

import com.example.museum.api.ApiResponse;
import com.example.museum.dto.CommentRequest;
import com.example.museum.dto.NewsCreateRequest;
import com.example.museum.dto.NewsActivityResponse;
import com.example.museum.dto.NewsUpdateRequest;
import com.example.museum.dto.ToggleResponse;
import com.example.museum.model.NewsComment;
import com.example.museum.model.NewsPost;
import com.example.museum.security.RequireAuth;
import com.example.museum.service.MuseumService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/news")
public class NewsController {
    private final MuseumService museumService;

    public NewsController(MuseumService museumService) {
        this.museumService = museumService;
    }

    @GetMapping("/posts")
    public ApiResponse<List<NewsPost>> listPosts(
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "q", required = false) String keyword,
            @RequestParam(value = "authorId", required = false) Long authorId,
            @RequestAttribute(value = "userId", required = false) Long userId
    ) {
        if ("mine".equalsIgnoreCase(type)) {
            if (userId == null) {
                throw new com.example.museum.api.ApiException(401, "Unauthorized");
            }
            return ApiResponse.ok(museumService.listNews(null, keyword, userId, userId));
        }
        return ApiResponse.ok(museumService.listNews(type, keyword, authorId, userId));
    }

    @RequireAuth
    @PostMapping("/posts")
    public ApiResponse<NewsPost> create(@RequestAttribute("userId") Long userId,
                                        @Valid @RequestBody NewsCreateRequest request) {
        return ApiResponse.ok(museumService.createNews(userId, request));
    }

    @RequireAuth
    @PutMapping("/posts/{id}")
    public ApiResponse<NewsPost> update(@RequestAttribute("userId") Long userId,
                                        @PathVariable Long id,
                                        @RequestBody NewsUpdateRequest request) {
        return ApiResponse.ok(museumService.updateNews(userId, id, request));
    }

    @RequireAuth
    @DeleteMapping("/posts/{id}")
    public ApiResponse<Void> delete(@RequestAttribute("userId") Long userId, @PathVariable Long id) {
        museumService.deleteNews(userId, id);
        return ApiResponse.ok("Deleted", null);
    }

    @GetMapping("/posts/{id}/comments")
    public ApiResponse<List<NewsComment>> comments(@PathVariable Long id) {
        return ApiResponse.ok(museumService.listComments(id));
    }

    @RequireAuth
    @PostMapping("/posts/{id}/comments")
    public ApiResponse<NewsComment> addComment(@RequestAttribute("userId") Long userId,
                                               @PathVariable Long id,
                                               @Valid @RequestBody CommentRequest request) {
        return ApiResponse.ok(museumService.addComment(userId, id, request));
    }

    @RequireAuth
    @PostMapping("/posts/{id}/like")
    public ApiResponse<ToggleResponse> like(@RequestAttribute("userId") Long userId, @PathVariable Long id) {
        return ApiResponse.ok(museumService.toggleLike(userId, id));
    }

    @RequireAuth
    @PostMapping("/posts/{id}/favorite")
    public ApiResponse<ToggleResponse> favorite(@RequestAttribute("userId") Long userId, @PathVariable Long id) {
        return ApiResponse.ok(museumService.toggleFavorite(userId, id));
    }

    @RequireAuth
    @PostMapping("/users/{authorId}/follow")
    public ApiResponse<ToggleResponse> follow(@RequestAttribute("userId") Long userId, @PathVariable Long authorId) {
        return ApiResponse.ok(museumService.toggleFollow(userId, authorId));
    }

    @RequireAuth
    @GetMapping("/me/activity")
    public ApiResponse<NewsActivityResponse> activity(@RequestAttribute("userId") Long userId) {
        return ApiResponse.ok(museumService.getNewsActivity(userId));
    }
}
