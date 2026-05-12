package com.example.museum.controller;

import com.example.museum.api.ApiResponse;
import com.example.museum.dto.AdminDashboardResponse;
import com.example.museum.dto.AdminKnowledgeCategoryRequest;
import com.example.museum.dto.AdminKnowledgeItemRequest;
import com.example.museum.dto.AdminCustomOrderAssignRequest;
import com.example.museum.dto.AdminCustomOrderStatusRequest;
import com.example.museum.dto.AdminOrderStatusRequest;
import com.example.museum.dto.AdminPageResult;
import com.example.museum.dto.AdminUserRoleRequest;
import com.example.museum.dto.AdminUserStatusRequest;
import com.example.museum.dto.NewsCreateRequest;
import com.example.museum.dto.NewsUpdateRequest;
import com.example.museum.dto.UserView;
import com.example.museum.model.CustomOrder;
import com.example.museum.model.KnowledgeCategory;
import com.example.museum.model.KnowledgeItem;
import com.example.museum.model.NewsPost;
import com.example.museum.model.Order;
import com.example.museum.model.Report;
import com.example.museum.security.RequireAdmin;
import com.example.museum.service.MuseumService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequireAdmin
public class AdminController {
    private final MuseumService museumService;

    public AdminController(MuseumService museumService) {
        this.museumService = museumService;
    }

    @GetMapping("/dashboard")
    public ApiResponse<AdminDashboardResponse> dashboard() {
        return ApiResponse.ok(museumService.getAdminDashboard());
    }

    @GetMapping("/users")
    public ApiResponse<AdminPageResult<UserView>> users(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "pageSize", required = false) Integer pageSize
    ) {
        return ApiResponse.ok(museumService.listUsersForAdminPaged(keyword, page, pageSize));
    }

    @GetMapping("/knowledge/categories")
    public ApiResponse<List<KnowledgeCategory>> knowledgeCategories() {
        return ApiResponse.ok(museumService.listKnowledgeCategoriesForAdmin());
    }

    @PostMapping("/knowledge/categories")
    public ApiResponse<KnowledgeCategory> createKnowledgeCategory(@Valid @RequestBody AdminKnowledgeCategoryRequest request) {
        return ApiResponse.ok(museumService.createKnowledgeCategoryByAdmin(request));
    }

    @PutMapping("/knowledge/categories/{id}")
    public ApiResponse<KnowledgeCategory> updateKnowledgeCategory(@PathVariable("id") Long id,
                                                                  @Valid @RequestBody AdminKnowledgeCategoryRequest request) {
        return ApiResponse.ok(museumService.updateKnowledgeCategoryByAdmin(id, request));
    }

    @DeleteMapping("/knowledge/categories/{id}")
    public ApiResponse<Void> deleteKnowledgeCategory(@PathVariable("id") Long id) {
        museumService.deleteKnowledgeCategoryByAdmin(id);
        return ApiResponse.ok("Deleted", null);
    }

    @GetMapping("/knowledge/items")
    public ApiResponse<AdminPageResult<KnowledgeItem>> knowledgeItems(
            @RequestParam(value = "categoryCode", required = false) String categoryCode,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "pageSize", required = false) Integer pageSize
    ) {
        return ApiResponse.ok(museumService.listKnowledgeItemsForAdminPaged(categoryCode, keyword, page, pageSize));
    }

    @PostMapping("/knowledge/items")
    public ApiResponse<KnowledgeItem> createKnowledgeItem(@Valid @RequestBody AdminKnowledgeItemRequest request) {
        return ApiResponse.ok(museumService.createKnowledgeItemByAdmin(request));
    }

    @PutMapping("/knowledge/items/{id}")
    public ApiResponse<KnowledgeItem> updateKnowledgeItem(@PathVariable("id") Long id,
                                                          @Valid @RequestBody AdminKnowledgeItemRequest request) {
        return ApiResponse.ok(museumService.updateKnowledgeItemByAdmin(id, request));
    }

    @DeleteMapping("/knowledge/items/{id}")
    public ApiResponse<Void> deleteKnowledgeItem(@PathVariable("id") Long id) {
        museumService.deleteKnowledgeItemByAdmin(id);
        return ApiResponse.ok("Deleted", null);
    }

    @PatchMapping("/users/{id}/status")
    public ApiResponse<UserView> updateUserStatus(@RequestAttribute("userId") Long adminUserId,
                                                  @PathVariable("id") Long userId,
                                                  @Valid @RequestBody AdminUserStatusRequest request) {
        return ApiResponse.ok(museumService.updateUserStatusByAdmin(adminUserId, userId, request.getStatus()));
    }

    @PatchMapping("/users/{id}/role")
    public ApiResponse<UserView> updateUserRole(@RequestAttribute("userId") Long adminUserId,
                                                @PathVariable("id") Long userId,
                                                @Valid @RequestBody AdminUserRoleRequest request) {
        return ApiResponse.ok(museumService.updateUserRoleByAdmin(adminUserId, userId, request.getRole()));
    }

    @GetMapping("/posts")
    public ApiResponse<AdminPageResult<NewsPost>> posts(
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "pageSize", required = false) Integer pageSize
    ) {
        return ApiResponse.ok(museumService.listNewsForAdminPaged(type, keyword, page, pageSize));
    }

    @PostMapping("/posts")
    public ApiResponse<NewsPost> createPost(@RequestAttribute("userId") Long adminUserId,
                                            @Valid @RequestBody NewsCreateRequest request) {
        return ApiResponse.ok(museumService.createNews(adminUserId, request));
    }

    @PutMapping("/posts/{id}")
    public ApiResponse<NewsPost> updatePost(@PathVariable("id") Long id,
                                            @RequestBody NewsUpdateRequest request) {
        return ApiResponse.ok(museumService.updateNewsByAdmin(id, request));
    }

    @DeleteMapping("/posts/{id}")
    public ApiResponse<Void> deletePost(@PathVariable("id") Long id) {
        museumService.deleteNewsByAdmin(id);
        return ApiResponse.ok("Deleted", null);
    }

    @GetMapping("/orders")
    public ApiResponse<AdminPageResult<Order>> orders(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "pageSize", required = false) Integer pageSize
    ) {
        return ApiResponse.ok(museumService.listOrdersForAdminPaged(page, pageSize));
    }

    @PatchMapping("/orders/{id}/status")
    public ApiResponse<Order> updateOrderStatus(@PathVariable("id") Long orderId,
                                                @Valid @RequestBody AdminOrderStatusRequest request) {
        return ApiResponse.ok(museumService.updateOrderStatusByAdmin(orderId, request.getStatus()));
    }

    @GetMapping("/custom/orders")
    public ApiResponse<AdminPageResult<CustomOrder>> customOrders(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "pageSize", required = false) Integer pageSize
    ) {
        return ApiResponse.ok(museumService.listCustomOrdersForAdminPaged(status, page, pageSize));
    }

    @PatchMapping("/custom/orders/{id}/status")
    public ApiResponse<CustomOrder> updateCustomOrderStatus(@PathVariable("id") Long orderId,
                                                            @Valid @RequestBody AdminCustomOrderStatusRequest request) {
        return ApiResponse.ok(museumService.updateCustomOrderStatusByAdmin(orderId, request.getStatus()));
    }

    @PatchMapping("/custom/orders/{id}/assign")
    public ApiResponse<CustomOrder> assignCustomOrderArtisan(@PathVariable("id") Long orderId,
                                                             @RequestBody(required = false) AdminCustomOrderAssignRequest request) {
        Long artisanUserId = request == null ? null : request.getArtisanUserId();
        return ApiResponse.ok(museumService.reassignCustomOrderArtisanByAdmin(orderId, artisanUserId));
    }

    @GetMapping("/reports")
    public ApiResponse<AdminPageResult<Report>> reports(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "pageSize", required = false) Integer pageSize
    ) {
        return ApiResponse.ok(museumService.listReportsForAdminPaged(page, pageSize));
    }

    @DeleteMapping("/reports/{id}")
    public ApiResponse<Void> deleteReport(@PathVariable("id") Long reportId) {
        museumService.deleteReportByAdmin(reportId);
        return ApiResponse.ok("Deleted", null);
    }
}
