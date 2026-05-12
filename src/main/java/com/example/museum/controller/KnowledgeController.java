package com.example.museum.controller;

import com.example.museum.api.ApiResponse;
import com.example.museum.model.KnowledgeCategory;
import com.example.museum.model.KnowledgeItem;
import com.example.museum.service.MuseumService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController {
    private final MuseumService museumService;

    public KnowledgeController(MuseumService museumService) {
        this.museumService = museumService;
    }

    @GetMapping("/categories")
    public ApiResponse<List<KnowledgeCategory>> categories() {
        return ApiResponse.ok(museumService.listKnowledgeCategories());
    }

    @GetMapping("/items")
    public ApiResponse<List<KnowledgeItem>> items(
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "q", required = false) String keyword
    ) {
        return ApiResponse.ok(museumService.listKnowledgeItems(category, keyword));
    }

    @GetMapping("/items/{id}")
    public ApiResponse<KnowledgeItem> item(@PathVariable Long id) {
        return ApiResponse.ok(museumService.getKnowledgeItem(id));
    }
}
