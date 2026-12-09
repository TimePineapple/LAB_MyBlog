package com.myblog.controller;

import com.myblog.dto.Result;
import com.myblog.service.AiService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ai/articles")
public class AiController {
    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/summarize")
    public Result<Summary> summarize(@Valid @RequestBody SummarizeRequest request) {
        return Result.ok(new Summary(aiService.summarize(request.articleId(), "short".equals(request.length()))));
    }

    public record SummarizeRequest(
            @NotNull(message = "必须提供文章 ID")
            @Positive(message = "文章 ID 必须为正整数") Long articleId,
            @Pattern(regexp = "short|standard", message = "摘要长度必须为 short 或 standard") String length) {
    }

    public record Summary(String summary) {
    }
}
