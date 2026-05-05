package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import bigleagues.ai.ConversationStore;
import bigleagues.ai.OllamaDto;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class ConversationStoreSystemTest {

    @Autowired
    private ConversationStore conversationStore;

    @BeforeEach
    void setup() {
        // Wipe every conversation - the store has no clearAll, so we iterate
        // by clearing any conversation IDs we touch in tests instead.
        conversationStore.clear("hugh-jass-chat");
        conversationStore.clear("anita-bath-chat");
        conversationStore.clear("ben-dover-chat");
        conversationStore.clear("bull-mancuso-chat");
    }

    @Test
    @Order(1)
    void testNewConversation_returnsEmptyHistory() {
        List<OllamaDto.Message> history = conversationStore.history("hugh-jass-chat");
        assertNotNull(history, "history() should never return null");
        assertTrue(history.isEmpty(), "Brand-new conversation should start empty");
    }

    @Test
    @Order(2)
    void testAppendAndRetrieve() {
        conversationStore.append("anita-bath-chat", new OllamaDto.Message("user", "What time is it"));
        conversationStore.append("anita-bath-chat", new OllamaDto.Message("assistant", "Bath time"));

        List<OllamaDto.Message> history = conversationStore.history("anita-bath-chat");
        assertEquals(2, history.size(), "Should have stored both messages");
        assertEquals("user", history.get(0).role());
        assertEquals("What time is it", history.get(0).content());
        assertEquals("assistant", history.get(1).role());
    }

    @Test
    @Order(3)
    void testConversationsAreIsolated() {
        conversationStore.append("hugh-jass-chat", new OllamaDto.Message("user", "Hugh's secret"));
        conversationStore.append("anita-bath-chat", new OllamaDto.Message("user", "Anita's secret"));

        List<OllamaDto.Message> hugh = conversationStore.history("hugh-jass-chat");
        List<OllamaDto.Message> anita = conversationStore.history("anita-bath-chat");

        assertEquals(1, hugh.size());
        assertEquals(1, anita.size());
        assertEquals("Hugh's secret", hugh.get(0).content());
        assertEquals("Anita's secret", anita.get(0).content());
    }

    @Test
    @Order(4)
    void testClearRemovesConversation() {
        conversationStore.append("ben-dover-chat", new OllamaDto.Message("user", "About to be wiped"));
        assertEquals(1, conversationStore.history("ben-dover-chat").size());

        conversationStore.clear("ben-dover-chat");

        // After clear, calling history() returns a brand new (empty) list
        List<OllamaDto.Message> after = conversationStore.history("ben-dover-chat");
        assertTrue(after.isEmpty(), "Cleared conversation should be empty afterwards");
    }

    @Test
    @Order(5)
    void testHistoryReturnsLiveListReference() {
        // history() returns the same backing list, so subsequent appends are visible
        List<OllamaDto.Message> live = conversationStore.history("bull-mancuso-chat");
        conversationStore.append("bull-mancuso-chat", new OllamaDto.Message("user", "fuhgeddaboudit"));

        // The previously-returned list reference should now reflect the new message
        assertEquals(1, live.size(),
                "history() should hand back a live reference, not a snapshot");
    }

    @Test
    @Order(6)
    void testSize_reflectsActiveConversations() {
        int baseline = conversationStore.size();

        conversationStore.history("hugh-jass-chat");
        conversationStore.history("anita-bath-chat");
        conversationStore.history("ben-dover-chat");

        assertTrue(conversationStore.size() >= baseline + 3,
                "size() should grow as new conversation IDs are touched");

        conversationStore.clear("hugh-jass-chat");
        conversationStore.clear("anita-bath-chat");
        conversationStore.clear("ben-dover-chat");
    }

    @Test
    @Order(7)
    void testClearOnUnknownConversation_isHarmless() {
        // Should not throw even if there is nothing to clear
        assertDoesNotThrow(() -> conversationStore.clear("never-existed-chat"));
    }

    @Test
    @Order(8)
    void testHistoryCreatesEntryOnFirstCall() {
        int sizeBefore = conversationStore.size();
        conversationStore.history("freshly-created-chat-id");
        int sizeAfter = conversationStore.size();

        assertEquals(sizeBefore + 1, sizeAfter,
                "First history() call for a new id should create an entry");

        conversationStore.clear("freshly-created-chat-id");
    }
}