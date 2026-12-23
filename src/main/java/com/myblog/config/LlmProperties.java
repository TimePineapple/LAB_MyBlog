package com.myblog.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "llm")
public record LlmProperties(String baseUrl, String apiKey, String model,
                            @DefaultValue("embedding-3") String embeddingModel) {
    @Override
    public String toString() {
        return "LlmProperties";
    }
}
