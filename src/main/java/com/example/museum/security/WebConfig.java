package com.example.museum.security;

import com.example.museum.service.MuseumService;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final MuseumService museumService;

    public WebConfig(MuseumService museumService) {
        this.museumService = museumService;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AuthInterceptor(museumService))
                .addPathPatterns("/api/**");
    }
}
