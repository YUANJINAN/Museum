package com.example.museum.security;

import com.example.museum.api.ApiException;
import com.example.museum.service.MuseumService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

public class AuthInterceptor implements HandlerInterceptor {
    private final MuseumService museumService;

    public AuthInterceptor(MuseumService museumService) {
        this.museumService = museumService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        boolean requireAdmin = handlerMethod.hasMethodAnnotation(RequireAdmin.class)
                || handlerMethod.getBeanType().isAnnotationPresent(RequireAdmin.class);
        boolean requireAuth = requireAdmin
                || handlerMethod.hasMethodAnnotation(RequireAuth.class)
                || handlerMethod.getBeanType().isAnnotationPresent(RequireAuth.class);

        String token = resolveToken(request);
        if (token == null || token.isBlank()) {
            if (requireAuth) {
                throw new ApiException(401, "Unauthorized");
            }
            return true;
        }

        Long userId = museumService.validateToken(token);
        if (userId == null) {
            if (requireAuth) {
                throw new ApiException(401, "Invalid token");
            }
            return true;
        }
        request.setAttribute("userId", userId);
        if (requireAdmin && !museumService.isAdmin(userId)) {
            throw new ApiException(403, "Admin only");
        }
        return true;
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
}
