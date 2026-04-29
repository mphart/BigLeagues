package bigleagues.ai;

import bigleagues.auth.AccessToken;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * Debug endpoint for the AI's data context. Lets you see exactly what the
 * model is being told about the BigLeagues database without sending a chat.
 *
 * <p>{@code GET /api/ai/context}            - global snapshot</p>
 * <p>{@code GET /api/ai/context?userId=42}  - global snapshot + that user's section</p>
 * @author Dylan Kramer
 */
@RestController
@RequestMapping("/api/ai/context")
public class ContextController {

    private final AppContextService appContext;

    public ContextController(AppContextService appContext) {
        this.appContext = appContext;
    }

    @GetMapping(produces = MediaType.TEXT_PLAIN_VALUE)
    public Mono<String> snapshot(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @RequestParam(required = false) Long userId) {
        requireValidToken(authHeader);
        // JPA work happens on the bounded-elastic scheduler so it never blocks
        // the WebFlux event loop.
        return Mono.fromCallable(() -> appContext.buildSnapshot(userId))
                .subscribeOn(Schedulers.boundedElastic());
    }

     // Validates the Bearer token.
    private void requireValidToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Missing or invalid Bearer token");
        }
        try {
            AccessToken token = AccessToken.parse(authHeader.substring(7).trim());
            token.getRequiredContent();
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