package com.myblog.controller;

import com.myblog.error.AiUpstreamException;
import com.myblog.service.AiService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.FutureTask;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/ai/articles")
public class AiStreamController {
    private static final Logger LOG = LoggerFactory.getLogger(AiStreamController.class);
    private final AiService aiService;
    private final AsyncTaskExecutor executor;

    public AiStreamController(AiService aiService, @Qualifier("applicationTaskExecutor") AsyncTaskExecutor executor) {
        this.aiService = aiService;
        this.executor = executor;
    }

    @GetMapping(value = "/summarize/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> summarize(
            @RequestParam @Positive Long articleId,
            @RequestParam(defaultValue = "standard") @Pattern(regexp = "short|standard") String length) {
        return open(articleId, onText -> aiService.streamSummary(articleId, "short".equals(length), onText));
    }

    @PostMapping(value = "/{articleId}/questions/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> answer(
            @PathVariable @Positive Long articleId, @Valid @RequestBody QuestionRequest request) {
        List<AiService.Turn> history = request.history().stream()
                .map(turn -> new AiService.Turn(turn.question(), turn.answer()))
                .toList();
        return open(articleId, onText -> aiService.streamAnswer(articleId, request.summary(),
                request.question().strip(), history, onText));
    }

    private ResponseEntity<SseEmitter> open(long articleId, Consumer<Consumer<String>> generate) {
        SseEmitter emitter = new SseEmitter(60_000L);
        FutureTask<Void> task = new FutureTask<>(() -> {
            try {
                emitter.send(SseEmitter.event().comment("connected"));
                generate.accept(text -> {
                    try {
                        send(emitter, Map.of("text", text));
                    } catch (IOException exception) {
                        throw new UncheckedIOException(exception);
                    }
                });
                send(emitter, Map.of("done", true));
                emitter.complete();
            } catch (IOException | UncheckedIOException exception) {
                LOG.debug("SSE client disconnected for article {}", articleId);
            } catch (AiUpstreamException exception) {
                if (!Thread.currentThread().isInterrupted()) {
                    LOG.warn("AI stream stopped for article {}: {}", articleId, exception.getMessage());
                }
                emitter.complete();
            } catch (RuntimeException exception) {
                if (!Thread.currentThread().isInterrupted()) {
                    LOG.warn("AI stream stopped for article {}: {}", articleId, exception.getClass().getSimpleName());
                }
                emitter.complete();
            }
            return null;
        });
        emitter.onCompletion(() -> task.cancel(true));
        emitter.onError(error -> task.cancel(true));
        emitter.onTimeout(() -> {
            task.cancel(true);
            emitter.complete();
        });
        executor.execute(task);
        return ResponseEntity.ok().contentType(MediaType.TEXT_EVENT_STREAM)
                .cacheControl(CacheControl.noCache().noTransform())
                .body(emitter);
    }

    private static void send(SseEmitter emitter, Map<String, ?> data) throws IOException {
        emitter.send(SseEmitter.event().data(data, MediaType.APPLICATION_JSON));
    }

    public record QuestionRequest(
            @NotBlank @Size(max = 4_000) String summary,
            @NotBlank @Size(max = 500) String question,
            @NotNull @Size(max = 3) List<@NotNull @Valid QuestionTurn> history) {}

    public record QuestionTurn(
            @NotBlank @Size(max = 500) String question,
            @NotBlank @Size(max = 4_000) String answer) {}
}
