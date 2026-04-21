package bigleagues.ai;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
/**
 * Backend controller for Ollama AI integration.
 * Allows frontend to call these endpoints
 * @author Dylan Kramer
 */

import java.util.List;

/**
 * Chat endpoints for the Android client
 * POST /api/ai/chat/stream streams the assistant reply as Server-Sent Events.
 * DELETE /api/ai/chat/{id} resets conversation memory for that conversationId.
 */
@RestController
@RequestMapping("/api/ai/chat")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private final OllamaService ollama;
    private final ConversationStore conversations;
    private final OllamaProperties props;

    public ChatController(OllamaService ollama,
                          ConversationStore conversations,
                          OllamaProperties props) {
        this.ollama = ollama;
        this.conversations = conversations;
        this.props = props;
    }

    /**
     * Streams the assistant's response token-by-token.
     * Event format:
     *   event: token    data: <partial content>
     *   event: token    data: <partial content>
     *   ...
     *   event: done     data: (empty)
     * On error, the stream emits an "error" event and closes.
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> stream(@Valid @RequestBody ChatRequest req) {
        List<OllamaDto.Message> history = conversations.history(req.conversationId());

        // Seed the system prompt once per conversation.
        if (history.isEmpty() && props.systemPrompt() != null && !props.systemPrompt().isBlank()) {
            conversations.append(req.conversationId(),
                    new OllamaDto.Message("system", props.systemPrompt()));
        }
        conversations.append(req.conversationId(),
                new OllamaDto.Message("user", req.message()));

        // Snapshot to avoid racing with any concurrent writes to the same conversation.
        List<OllamaDto.Message> snapshot = List.copyOf(history);

        // Buffer the streamed reply so we can persist it in history once complete.
        StringBuilder full = new StringBuilder();

        Flux<ServerSentEvent<String>> tokens = ollama.streamChat(snapshot)
                .doOnNext(full::append)
                .map(chunk -> ServerSentEvent.<String>builder(chunk).event("token").build());

        Mono<ServerSentEvent<String>> done = Mono.fromCallable(() -> {
            if (!full.isEmpty()) {
                conversations.append(req.conversationId(),
                        new OllamaDto.Message("assistant", full.toString()));
            }
            return ServerSentEvent.<String>builder("").event("done").build();
        });

        return tokens
                .concatWith(done)
                .onErrorResume(err -> {
                    log.error("Stream failed for conversation={}: {}",
                            req.conversationId(), err.getMessage());
                    return Flux.just(ServerSentEvent.<String>builder(
                            "Sorry, something went wrong.").event("error").build());
                });
    }

    // Reset a conversation's memory. Called from the app on logout or "new chat".
    @DeleteMapping("/{conversationId}")
    public Mono<Void> reset(@PathVariable String conversationId) {
        conversations.clear(conversationId);
        return Mono.empty();
    }
}
