package com.myblog.controller;

import com.myblog.dto.Result;
import com.myblog.service.RagService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ai/rag")
public class RagController {
    private final RagService rag;

    public RagController(RagService rag) {
        this.rag = rag;
    }

    @PostMapping("/index")
    public Result<RagService.IndexResult> index(@Valid @RequestBody IndexRequest request) {
        if (!"all".equals(request.scope())) {
            throw new IllegalArgumentException("索引范围请填写 all。");
        }
        return Result.ok(rag.indexAll());
    }

    @PostMapping("/ask")
    public Result<RagService.Answer> ask(@Valid @RequestBody AskRequest request) {
        return Result.ok(rag.ask(request.question().strip()));
    }

    public record IndexRequest(@NotBlank String scope) {}

    public record AskRequest(
            @NotBlank(message = "请输入问题。")
            @Size(max = 1000, message = "问题不能超过 1000 个字符。")
            String question) {}
}
