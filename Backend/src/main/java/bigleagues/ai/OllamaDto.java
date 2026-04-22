package bigleagues.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Wire types for talking to Ollama's {@code /api/chat} endpoint.
 * Basically models what is sent and received from Ollama
 * @author Dylan Kramer
 */
public final class OllamaDto {

    private OllamaDto() {}

    // Request body for POST /api/chat.
    public record ChatRequest(
            String model,
            List<Message> messages,
            boolean stream
    ) {}

    // A single conversation turn. Role is one of "system", "user", "assistant".
    public record Message(String role, String content) {}

    /**
     * Ollama streams one JSON object per line when {@code stream=true}.
     * Each line contains a {@link Message} fragment and a {@code done} flag
     * that flips true on the final line.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChatResponse(
            String model,
            Message message,
            boolean done
    ) {}
}
