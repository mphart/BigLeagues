package bigleagues.ai;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In-memory per-conversation chat history.
 * Allows the AI to continue learning by using previous chats
 * @author Dylan Kramer
 */
@Component
public class ConversationStore {

    private static final int IDLE_TTL_MINUTES = 60;

    private final Map<String, Entry> store = new ConcurrentHashMap<>();

    // Returns the live list for a conversation (creating it if absent). Touches the timestamp. */
    public List<OllamaDto.Message> history(String conversationId) {
        Entry entry = store.compute(conversationId, (id, existing) -> {
            if (existing == null || existing.isExpired()) {
                return new Entry();
            }
            existing.touch();
            return existing;
        });
        return entry.messages;
    }

    public void append(String conversationId, OllamaDto.Message msg) {
        history(conversationId).add(msg);
    }

    public void clear(String conversationId) {
        store.remove(conversationId);
    }

    public int size() {
        return store.size();
    }

    private static final class Entry {
        final List<OllamaDto.Message> messages = new CopyOnWriteArrayList<>();
        volatile Instant lastAccess = Instant.now();

        void touch() {
            lastAccess = Instant.now();
        }

        boolean isExpired() {
            return lastAccess.isBefore(Instant.now().minusSeconds(IDLE_TTL_MINUTES * 60L));
        }
    }
}
