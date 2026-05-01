package bigleagues.ai;

import bigleagues.auth.AccessToken;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.List;

/**
 * Chat endpoints for the Android client.
 * Endpoints:
 *   POST   /api/ai/chat/stream   – streams the reply as SSE token events
 *   DELETE /api/ai/chat/{id}     – wipes conversation memory
 *
 * @author Dylan Kramer
 */
@RestController
@RequestMapping("/api/ai/chat")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    /**
     * How long to keep the SSE connection open waiting for Ollama.
     * Set generously — a slow model can take 30-40 s to start the first token.
     */
    private static final long SSE_TIMEOUT_MS = 120_000L;

    private final OllamaService ollama;
    private final ConversationStore conversations;
    private final OllamaProperties props;
    private final AppContextService appContext;

    public ChatController(OllamaService ollama,
                          ConversationStore conversations,
                          OllamaProperties props,
                          AppContextService appContext) {
        this.ollama = ollama;
        this.conversations = conversations;
        this.props = props;
        this.appContext = appContext;
    }

    /**
     * Streams the assistant reply token-by-token as Server-Sent Events.
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(
            @Valid @RequestBody ChatRequest req,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {

        Long userId = requireUserId(authHeader);

        // Build the outgoing message list — same logic as before.
        List<OllamaDto.Message> history = conversations.history(req.conversationId());
        if (history.isEmpty() && props.systemPrompt() != null && !props.systemPrompt().isBlank()) {
            conversations.append(req.conversationId(),
                    new OllamaDto.Message("system", props.systemPrompt()));
        }
        conversations.append(req.conversationId(),
                new OllamaDto.Message("user", req.message()));

        List<OllamaDto.Message> stored = List.copyOf(history);
        OllamaDto.Message dataMsg = new OllamaDto.Message("system", appContext.buildSnapshot(userId));

        List<OllamaDto.Message> outgoing = new ArrayList<>(stored.size() + 2);
        if (!stored.isEmpty() && "system".equals(stored.get(0).role())) {
            outgoing.add(stored.get(0));                        // persona prompt
            outgoing.add(dataMsg);                              // live data snapshot
            outgoing.addAll(stored.subList(1, stored.size())); // prior turns
        } else {
            outgoing.add(dataMsg);
            outgoing.addAll(stored);
        }

        // Create the emitter. The servlet container keeps the HTTP connection
        // open until complete() / completeWithError() / timeout is called.
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        StringBuilder full = new StringBuilder();

        // Subscribe to the Flux on a virtual thread so we never block the
        // servlet thread. Each token is pushed directly into the emitter.
        ollama.streamChat(outgoing)
                .subscribe(
                        chunk -> {
                            try {
                                full.append(chunk);
                                emitter.send(SseEmitter.event()
                                        .name("token")
                                        .data(chunk));
                            } catch (Exception e) {
                                log.warn("Failed to send token to client: {}", e.getMessage());
                                emitter.complete();
                            }
                        },
                        err -> {
                            // Use complete() not completeWithError() — completeWithError triggers
                            // Spring's exception handler which tries to serialize a LinkedHashMap
                            // as text/event-stream and throws HttpMessageNotWritableException.
                            log.error("Ollama stream error for conversation={}: {}",
                                    req.conversationId(), err.getMessage());
                            try {
                                emitter.send(SseEmitter.event()
                                        .name("error")
                                        .data("Sorry, something went wrong."));
                            } catch (Exception ignored) {}
                            emitter.complete();
                        },
                        () -> {
                            // Persist the full reply to conversation history.
                            if (!full.isEmpty()) {
                                conversations.append(req.conversationId(),
                                        new OllamaDto.Message("assistant", full.toString()));
                            }
                            try {
                                emitter.send(SseEmitter.event().name("done").data(""));
                            } catch (Exception ignored) {}
                            emitter.complete();
                        }
                );

        return emitter;
    }

    /** Wipes memory for a conversation. Call on logout or "New Chat". */
    @DeleteMapping("/{conversationId}")
    public void reset(
            @PathVariable String conversationId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        requireUserId(authHeader); // auth check
        conversations.clear(conversationId);
    }

    /**
     * Validates the Bearer token and returns the user id.
     */
    private Long requireUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Missing or invalid Bearer token");
        }
        try {
            AccessToken token = AccessToken.parse(authHeader.substring(7).trim());
            return token.getRequiredContent().getSub();
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Invalid or malformed Bearer token");
        } catch (SecurityException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Invalid or expired token: " + e.getMessage());
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Token validation failed");
        }
    }
}