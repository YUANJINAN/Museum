package com.example.museum.controller;

import com.example.museum.api.ApiResponse;
import com.example.museum.dto.OrderCreateRequest;
import com.example.museum.model.Order;
import com.example.museum.model.Product;
import com.example.museum.security.RequireAuth;
import com.example.museum.service.MuseumService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ProductController {
    private final MuseumService museumService;

    public ProductController(MuseumService museumService) {
        this.museumService = museumService;
    }

    @GetMapping("/products")
    public ApiResponse<List<Product>> listProducts(
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "q", required = false) String keyword
    ) {
        return ApiResponse.ok(museumService.listProducts(type, keyword));
    }

    @GetMapping("/products/{id}")
    public ApiResponse<Product> getProduct(@PathVariable Long id) {
        return ApiResponse.ok(museumService.getProduct(id));
    }

    @RequireAuth
    @PostMapping("/orders")
    public ApiResponse<Order> createOrder(@RequestAttribute("userId") Long userId,
                                          @Valid @RequestBody OrderCreateRequest request) {
        return ApiResponse.ok(museumService.createOrder(userId, request));
    }

    @RequireAuth
    @GetMapping("/orders/mine")
    public ApiResponse<List<Order>> listMyOrders(@RequestAttribute("userId") Long userId) {
        return ApiResponse.ok(museumService.listOrders(userId));
    }

    @RequireAuth
    @PostMapping("/orders/{id}/pay")
    public ApiResponse<Order> payOrder(@RequestAttribute("userId") Long userId, @PathVariable("id") Long orderId) {
        return ApiResponse.ok(museumService.payOrderByUser(userId, orderId));
    }

    @RequireAuth
    @PostMapping("/orders/{id}/cancel")
    public ApiResponse<Order> cancelOrder(@RequestAttribute("userId") Long userId, @PathVariable("id") Long orderId) {
        return ApiResponse.ok(museumService.cancelOrderByUser(userId, orderId));
    }
}
