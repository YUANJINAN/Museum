package com.example.museum.controller;

import com.example.museum.api.ApiResponse;
import com.example.museum.dto.LoginRequest;
import com.example.museum.dto.LoginResponse;
import com.example.museum.dto.RegisterRequest;
import com.example.museum.dto.UpdateProfileRequest;
import com.example.museum.dto.UserView;
import com.example.museum.security.RequireAuth;
import com.example.museum.service.MuseumService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final MuseumService museumService;

    public AuthController(MuseumService museumService) {
        this.museumService = museumService;
    }

    @PostMapping("/register")
    public ApiResponse<UserView> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok(museumService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        return ApiResponse.ok(museumService.login(request, resolveClientIp(httpRequest)));
    }

    @RequireAuth
    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        String token = resolveToken(request);
        museumService.logout(token);
        return ApiResponse.ok("Logged out", null);
    }

    @RequireAuth
    @DeleteMapping("/account")
    public ApiResponse<Void> deleteAccount(@RequestAttribute("userId") Long userId) {
        museumService.deleteAccount(userId);
        return ApiResponse.ok("Account deleted", null);
    }

    @RequireAuth
    @GetMapping("/me")
    public ApiResponse<UserView> me(@RequestAttribute("userId") Long userId) {
        return ApiResponse.ok(museumService.getUser(userId));
    }

    @RequireAuth
    @PutMapping("/profile")
    public ApiResponse<UserView> updateProfile(@RequestAttribute("userId") Long userId,
                                               @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok(museumService.updateProfile(userId, request));
    }

    private String resolveToken(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7);
        }
        String token = request.getHeader("X-Auth-Token");
        if (token != null && !token.isBlank()) {
            return token;
        }
        return null;
    }

    private String resolveClientIp(HttpServletRequest request) {
        String[] headerKeys = {
                "X-Forwarded-For",
                "X-Real-IP",
                "Proxy-Client-IP",
                "WL-Proxy-Client-IP"
        };
        for (String key : headerKeys) {
            String value = request.getHeader(key);
            if (value == null || value.isBlank() || "unknown".equalsIgnoreCase(value)) {
                continue;
            }
            String first = value.split(",")[0].trim();
            if (!first.isBlank()) {
                return first;
            }
        }
        return request.getRemoteAddr();
    }
}
