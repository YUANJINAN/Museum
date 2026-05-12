package com.example.museum.controller;

import com.example.museum.api.ApiResponse;
import com.example.museum.dto.CustomAiDraftRequest;
import com.example.museum.dto.CustomAiDraftResponse;
import com.example.museum.dto.CustomAiImageRequest;
import com.example.museum.dto.CustomAiImageTaskResponse;
import com.example.museum.dto.CustomOrderCreateRequest;
import com.example.museum.model.CustomOrder;
import com.example.museum.model.CustomPlatformOverview;
import com.example.museum.model.CustomProductTemplate;
import com.example.museum.security.RequireAuth;
import com.example.museum.service.MuseumService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/custom")
public class CustomizationController {
    private final MuseumService museumService;

    public CustomizationController(MuseumService museumService) {
        this.museumService = museumService;
    }

    @GetMapping("/templates")
    public ApiResponse<List<CustomProductTemplate>> templates() {
        return ApiResponse.ok(museumService.listCustomTemplates());
    }

    @GetMapping("/overview")
    public ApiResponse<CustomPlatformOverview> overview() {
        return ApiResponse.ok(museumService.getCustomPlatformOverview());
    }

    @RequireAuth
    @PostMapping("/ai/draft")
    public ApiResponse<CustomAiDraftResponse> generateAiDraft(@RequestAttribute("userId") Long userId,
                                                              @Valid @RequestBody CustomAiDraftRequest request) {
        return ApiResponse.ok(museumService.generateCustomAiDraft(userId, request));
    }

    @RequireAuth
    @PostMapping("/ai/image")
    public ApiResponse<CustomAiImageTaskResponse> generateAiImage(@RequestAttribute("userId") Long userId,
                                                                  @Valid @RequestBody CustomAiImageRequest request) {
        return ApiResponse.ok(museumService.submitCustomAiImageTask(userId, request));
    }

    @RequireAuth
    @GetMapping("/ai/image/{taskId}")
    public ApiResponse<CustomAiImageTaskResponse> getAiImageTask(@RequestAttribute("userId") Long userId,
                                                                 @PathVariable String taskId) {
        return ApiResponse.ok(museumService.getCustomAiImageTask(userId, taskId));
    }

    @RequireAuth
    @PostMapping("/orders")
    public ApiResponse<CustomOrder> createOrder(@RequestAttribute("userId") Long userId,
                                                @Valid @RequestBody CustomOrderCreateRequest request) {
        return ApiResponse.ok(museumService.createCustomOrder(userId, request));
    }

    @RequireAuth
    @GetMapping("/orders/mine")
    public ApiResponse<List<CustomOrder>> listMyOrders(@RequestAttribute("userId") Long userId) {
        return ApiResponse.ok(museumService.listMyCustomOrders(userId));
    }
}
