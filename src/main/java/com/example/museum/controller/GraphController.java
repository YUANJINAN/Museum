package com.example.museum.controller;

import com.example.museum.api.ApiResponse;
import com.example.museum.dto.GraphResponse;
import com.example.museum.service.MuseumService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/graph")
public class GraphController {
    private final MuseumService museumService;

    public GraphController(MuseumService museumService) {
        this.museumService = museumService;
    }

    @GetMapping
    public ApiResponse<GraphResponse> graph() {
        return ApiResponse.ok(museumService.getGraph());
    }
}
