package com.example.museum.controller;

import com.example.museum.api.ApiResponse;
import com.example.museum.dto.ReportRequest;
import com.example.museum.service.MuseumService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final MuseumService museumService;

    public ReportController(MuseumService museumService) {
        this.museumService = museumService;
    }

    @PostMapping
    public ApiResponse<Long> createReport(@RequestAttribute(value = "userId", required = false) Long userId,
                                          @Valid @RequestBody ReportRequest request) {
        return ApiResponse.ok(museumService.createReport(userId, request));
    }
}
