package com.myblog.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "llm")
public record LlmProperties(String baseUrl, String apiKey, String model) {
    @Override
    public String toString() {
        return "LlmProperties";
    }
}
