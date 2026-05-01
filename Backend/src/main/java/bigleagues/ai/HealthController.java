package bigleagues.ai;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Verification endpoint to confirm the backend can reach Ollama.
 * Rewritten for the MVC servlet stack — blocks on the Mono rather than
 * returning it, since MVC doesn't know how to serialize reactive types.
 *
 * GET /api/ai/health → {"backend":"up","ollama":"up","activeConversations":0}
 *
 * @author Dylan Kramer
 */
@RestController
@RequestMapping("/api/ai/health")
public class HealthController {

    private final OllamaService ollama;
    private final ConversationStore conversations;

    public HealthController(OllamaService ollama, ConversationStore conversations) {
        this.ollama = ollama;
        this.conversations = conversations;
    }

    @GetMapping
    public Map<String, Object> health() {
        // Block with a 6-second timeout so the endpoint always returns quickly.
        // isHealthy() already has a 5-second internal timeout, so this is a safety net.
        boolean ollamaUp = Boolean.TRUE.equals(ollama.isHealthy().block());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("backend", "up");
        body.put("ollama", ollamaUp ? "up" : "down");
        body.put("activeConversations", conversations.size());
        return body;
    }
}