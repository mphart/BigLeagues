package bigleagues.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Turns application.properties values for Ollama into Java objects
 * @author Dylan Kramer
 **/

@ConfigurationProperties(prefix = "ollama")
public record OllamaProperties(
        String baseUrl,
        String model,
        String apiKey,
        int connectTimeoutMs,
        int firstByteTimeoutSeconds,
        String systemPrompt
) {
    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }
}
