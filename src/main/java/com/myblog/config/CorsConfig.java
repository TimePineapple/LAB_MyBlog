package com.myblog.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration(proxyBeanMethods = false)
public class CorsConfig implements WebMvcConfigurer {
    private static final String FRONTEND_ORIGIN = "http://localhost:5173";

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/articles")
                .allowedOrigins(FRONTEND_ORIGIN)
                .allowedMethods("GET", "POST");

        registry.addMapping("/articles/{id}")
                .allowedOrigins(FRONTEND_ORIGIN)
                .allowedMethods("GET", "PUT", "DELETE");

        registry.addMapping("/ai/articles/summarize")
                .allowedOrigins(FRONTEND_ORIGIN)
                .allowedMethods("POST");

        registry.addMapping("/ai/articles/summarize/stream")
                .allowedOrigins(FRONTEND_ORIGIN)
                .allowedMethods("GET");

        registry.addMapping("/ai/articles/{id}/questions/stream")
                .allowedOrigins(FRONTEND_ORIGIN)
                .allowedMethods("POST");

        registry.addMapping("/ai/rag/ask")
                .allowedOrigins(FRONTEND_ORIGIN)
                .allowedMethods("POST");

        registry.addMapping("/experiences")
                .allowedOrigins(FRONTEND_ORIGIN)
                .allowedMethods("GET", "POST");

        registry.addMapping("/experiences/{id}")
                .allowedOrigins(FRONTEND_ORIGIN)
                .allowedMethods("GET", "PUT", "DELETE");
    }
}
