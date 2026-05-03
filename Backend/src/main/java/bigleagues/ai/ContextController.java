package bigleagues.ai;

import bigleagues.auth.AccessToken;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Debug endpoint that returns the exact text snapshot the AI model receives
 * as its system message.
 * GET /api/ai/context            – global snapshot
 * GET /api/ai/context?userId=42  – global snapshot + that user's section
 *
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
    public String snapshot(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @RequestParam(required = false) Long userId) {
        requireValidToken(authHeader);
        return appContext.buildSnapshot(userId);
    }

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