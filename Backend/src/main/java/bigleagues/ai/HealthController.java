package bigleagues.ai;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Verification endpoint to confirm backend can reach Ollama.
 * Check that it's up: curl /api/ai/health before assuming the frontend is broken.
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
    public Mono<Map<String, Object>> health() {
        return ollama.isHealthy().map(ok -> {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("backend", "up");
            body.put("ollama", ok ? "up" : "down");
            body.put("activeConversations", conversations.size());
            return body;
        });
    }
}
