package bigleagues.ai;

import bigleagues.auth.AccessToken;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
/**
 * Backend controller for Ollama AI integration.
 * Allows frontend to call these endpoints
 * @author Dylan Kramer
 */

import java.util.ArrayList;
import java.util.List;

/**
 * Chat endpoints for the Android client.
 * <ul>
 *   <li>POST /api/ai/chat/stream - streams the assistant reply as Server-Sent Events.</li>
 *   <li>DELETE /api/ai/chat/{id} - resets conversation memory for that conversationId.</li>
 * </ul>
 *
 * <p>Both endpoints require a valid {@code Authorization: Bearer <token>} header,
 * matching the auth pattern used by the rest of the BigLeagues API. Invalid or
 * missing tokens get a 401 response before any work happens.
 *
 * <p>On every chat turn this controller injects a fresh {@link AppContextService}
 * snapshot (leagues with rules and members, teams with rosters, upcoming games,
 * recent results) as a system message so the model can answer questions like
 * "when is team 1's next game" or "who's on the Cyclones" against live data.
 * The snapshot is NOT persisted to the conversation history, so it stays current
 * and never bloats the stored transcript. The user resolved from the token also
 * gets a "current user" section so "my next game"-style questions work.
 */
@RestController
@RequestMapping("/api/ai/chat")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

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
     * Streams the assistant's response token-by-token.
     * Event format:
     *   event: token    data: <partial content>
     *   event: token    data: <partial content>
     *   ...
     *   event: done     data: (empty)
     * On error, the stream emits an "error" event and closes.
     * On missing/invalid auth, returns HTTP 401 before opening the stream.
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> stream(
            @Valid @RequestBody ChatRequest req,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {

        Long userId = requireUserId(authHeader);

        List<OllamaDto.Message> history = conversations.history(req.conversationId());

        // Seed the persona system prompt once per conversation.
        if (history.isEmpty() && props.systemPrompt() != null && !props.systemPrompt().isBlank()) {
            conversations.append(req.conversationId(),
                    new OllamaDto.Message("system", props.systemPrompt()));
        }
        conversations.append(req.conversationId(),
                new OllamaDto.Message("user", req.message()));

        // Snapshot the stored history. Build the outgoing message list with a FRESH
        // data-snapshot system message inserted right after the persona prompt.
        // The data snapshot is intentionally NOT stored, so it stays current next turn.
        List<OllamaDto.Message> stored = List.copyOf(history);
        OllamaDto.Message dataMsg = new OllamaDto.Message("system", appContext.buildSnapshot(userId));

        List<OllamaDto.Message> outgoing = new ArrayList<>(stored.size() + 1);
        if (!stored.isEmpty() && "system".equals(stored.get(0).role())) {
            outgoing.add(stored.get(0));               // persona prompt
            outgoing.add(dataMsg);                     // live data snapshot
            outgoing.addAll(stored.subList(1, stored.size())); // user/assistant turns
        } else {
            outgoing.add(dataMsg);
            outgoing.addAll(stored);
        }

        // Buffer the streamed reply so we can persist it in history once complete.
        StringBuilder full = new StringBuilder();

        Flux<ServerSentEvent<String>> tokens = ollama.streamChat(outgoing)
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
    public Mono<Void> reset(
            @PathVariable String conversationId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        requireUserId(authHeader);
        conversations.clear(conversationId);
        return Mono.empty();
    }

    /**
     * Validates the Bearer token and returns the user id. Mirrors the auth pattern
     * used by the rest of the API (see GameController, TeamController, etc.) but
     * surfaces failures as {@link ResponseStatusException} so they're handled
     * cleanly by WebFlux's reactive pipeline before any SSE stream opens.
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