package bigleagues.ai;

import io.netty.channel.ChannelOption;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.List;

/**
 * Thin client over Ollama's HTTP API. Streams chat completions as a Flux
 * of plain-text content chunks (one emission per token-ish fragment).
 * Ollama's /api/chat endpoint returns NDJSON (one JSON object per line)
 * when stream=true. We tell WebClient to decode it as a Flux of
 * ChatResponse objects and project out just the content.
 * @author Dylan Kramer
 */
@Service
public class OllamaService {

    private static final Logger log = LoggerFactory.getLogger(OllamaService.class);
    private static final MediaType NDJSON = MediaType.parseMediaType("application/x-ndjson");

    private final WebClient client;
    private final OllamaProperties props;

    public OllamaService(OllamaProperties props) {
        this.props = props;

        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, props.connectTimeoutMs())
                .responseTimeout(Duration.ofSeconds(props.firstByteTimeoutSeconds()))
                .keepAlive(true);

        WebClient.Builder builder = WebClient.builder()
                .baseUrl(props.baseUrl())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .codecs(c -> c.defaultCodecs().maxInMemorySize(10 * 1024 * 1024));

        if (props.hasApiKey()) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + props.apiKey());
        }

        this.client = builder.build();
        log.info("Ollama client configured: baseUrl={}, model={}, auth={}",
                props.baseUrl(), props.model(), props.hasApiKey() ? "enabled" : "disabled");
    }

    /**
     * Stream a chat response from Ollama.
     *
     * @param conversation the full message history (system + user + assistant turns so far).
     * @return a Flux of partial content strings. Emits completion when Ollama sends done=true.
     */
    public Flux<String> streamChat(List<OllamaDto.Message> conversation) {
        OllamaDto.ChatRequest body = new OllamaDto.ChatRequest(props.model(), conversation, true);

        return client.post()
                .uri("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(NDJSON)
                .bodyValue(body)
                .retrieve()
                .bodyToFlux(OllamaDto.ChatResponse.class)
                .takeUntil(OllamaDto.ChatResponse::done)
                .mapNotNull(r -> r.message() == null ? null : r.message().content())
                .filter(s -> !s.isEmpty())
                .doOnError(e -> log.error("Ollama stream failed: {}", e.getMessage()));
    }

    /**
     * Lightweight reachability check. Calls GET /api/tags which lists installed models.
     * Returns true on any 2xx, false on error or timeout.
     */
    public Mono<Boolean> isHealthy() {
        return client.get()
                .uri("/api/tags")
                .retrieve()
                .toBodilessEntity()
                .map(r -> r.getStatusCode().is2xxSuccessful())
                .timeout(Duration.ofSeconds(5))
                .onErrorReturn(false);
    }
}
