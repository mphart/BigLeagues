package bigleagues;

import org.junit.jupiter.api.*;

import bigleagues.ai.ChatRequest;
import bigleagues.ai.ConversationStore;
import bigleagues.ai.OllamaDto;
import bigleagues.ai.OllamaProperties;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class AiAndConfigCoverageSystemTest {

    // ---------- ConversationStore (no Spring context, just new it) ----------

    @Test
    @Order(1)
    void testConversationStore_historyCreatesEmptyList() {
        ConversationStore store = new ConversationStore();
        List<OllamaDto.Message> hist = store.history("conv-A");
        assertNotNull(hist);
        assertTrue(hist.isEmpty(),
                "history() must return a fresh empty list on first access");
    }

    @Test
    @Order(2)
    void testConversationStore_appendAndRetrieve() {
        ConversationStore store = new ConversationStore();
        OllamaDto.Message m1 = new OllamaDto.Message("user", "hello");
        OllamaDto.Message m2 = new OllamaDto.Message("assistant", "hi back");
        store.append("conv-B", m1);
        store.append("conv-B", m2);

        List<OllamaDto.Message> hist = store.history("conv-B");
        assertEquals(2, hist.size());
        assertEquals("hello", hist.get(0).content());
        assertEquals("hi back", hist.get(1).content());
    }

    @Test
    @Order(3)
    void testConversationStore_size() {
        ConversationStore store = new ConversationStore();
        assertEquals(0, store.size());
        store.append("c1", new OllamaDto.Message("user", "x"));
        store.append("c2", new OllamaDto.Message("user", "y"));
        assertEquals(2, store.size());
    }

    @Test
    @Order(4)
    void testConversationStore_clearRemovesEntry() {
        ConversationStore store = new ConversationStore();
        store.append("conv-clear", new OllamaDto.Message("user", "x"));
        assertEquals(1, store.size());
        store.clear("conv-clear");
        assertEquals(0, store.size());
    }

    @Test
    @Order(5)
    void testConversationStore_clearMissingIsNoop() {
        ConversationStore store = new ConversationStore();
        assertDoesNotThrow(() -> store.clear("does-not-exist"));
        assertEquals(0, store.size());
    }

    @Test
    @Order(6)
    void testConversationStore_independentConversations() {
        ConversationStore store = new ConversationStore();
        store.append("conv-X", new OllamaDto.Message("user", "for X"));
        store.append("conv-Y", new OllamaDto.Message("user", "for Y"));
        assertEquals(1, store.history("conv-X").size());
        assertEquals(1, store.history("conv-Y").size());
        assertNotEquals(store.history("conv-X").get(0).content(),
                store.history("conv-Y").get(0).content());
    }

    @Test
    @Order(7)
    void testConversationStore_historyTouchesExistingEntry() {
        ConversationStore store = new ConversationStore();
        store.append("touch", new OllamaDto.Message("user", "first"));
        // Re-fetching should not lose the content
        List<OllamaDto.Message> hist = store.history("touch");
        hist.add(new OllamaDto.Message("user", "second"));
        assertEquals(2, store.history("touch").size());
    }

    // ---------- OllamaProperties record ----------

    @Test
    @Order(8)
    void testOllamaProperties_hasApiKey_present() {
        OllamaProperties p = new OllamaProperties(
                "http://x", "llama3.2", "secret", 1000, 30, "be helpful");
        assertTrue(p.hasApiKey());
    }

    @Test
    @Order(9)
    void testOllamaProperties_hasApiKey_null() {
        OllamaProperties p = new OllamaProperties(
                "http://x", "llama3.2", null, 1000, 30, "be helpful");
        assertFalse(p.hasApiKey());
    }

    @Test
    @Order(10)
    void testOllamaProperties_hasApiKey_blank() {
        OllamaProperties p = new OllamaProperties(
                "http://x", "llama3.2", "   ", 1000, 30, "be helpful");
        assertFalse(p.hasApiKey(),
                "Whitespace-only api key must be treated as missing");
    }

    @Test
    @Order(11)
    void testOllamaProperties_accessors() {
        OllamaProperties p = new OllamaProperties(
                "http://oai", "llama3.2", "sk", 5000, 60, "Be Big AI");
        assertEquals("http://oai", p.baseUrl());
        assertEquals("llama3.2", p.model());
        assertEquals("sk", p.apiKey());
        assertEquals(5000, p.connectTimeoutMs());
        assertEquals(60, p.firstByteTimeoutSeconds());
        assertEquals("Be Big AI", p.systemPrompt());
    }

    @Test
    @Order(12)
    void testOllamaProperties_recordEqualityAndHash() {
        OllamaProperties a = new OllamaProperties("u", "m", "k", 1, 2, "s");
        OllamaProperties b = new OllamaProperties("u", "m", "k", 1, 2, "s");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    // ---------- OllamaDto records (extra method exec) ----------

    @Test
    @Order(13)
    void testOllamaDto_messageRecordToString() {
        OllamaDto.Message m = new OllamaDto.Message("user", "hi");
        assertNotNull(m.toString());
        assertTrue(m.toString().contains("user"));
        assertTrue(m.toString().contains("hi"));
    }

    @Test
    @Order(14)
    void testOllamaDto_chatRequestStreamFlagFalse() {
        OllamaDto.Message m = new OllamaDto.Message("user", "hi");
        OllamaDto.ChatRequest req = new OllamaDto.ChatRequest("llama3.2", List.of(m), false);
        assertFalse(req.stream());
        assertEquals(1, req.messages().size());
    }

    @Test
    @Order(15)
    void testOllamaDto_chatResponseAccessorsAndEqualityWithNullMessage() {
        OllamaDto.ChatResponse a = new OllamaDto.ChatResponse("llama3.2", null, true);
        OllamaDto.ChatResponse b = new OllamaDto.ChatResponse("llama3.2", null, true);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNull(a.message());
    }

    @Test
    @Order(16)
    void testOllamaDto_chatRequestRecordEquality() {
        OllamaDto.Message m = new OllamaDto.Message("user", "x");
        OllamaDto.ChatRequest a = new OllamaDto.ChatRequest("model", List.of(m), true);
        OllamaDto.ChatRequest b = new OllamaDto.ChatRequest("model", List.of(m), true);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    @Order(17)
    void testChatRequest_recordEqualityVariations() {
        ChatRequest a = new ChatRequest("c1", "m1");
        ChatRequest b = new ChatRequest("c1", "m1");
        ChatRequest c = new ChatRequest("c2", "m1");
        ChatRequest d = new ChatRequest("c1", "m2");
        assertEquals(a, b);
        assertNotEquals(a, c);
        assertNotEquals(a, d);
    }

    @Test
    @Order(18)
    void testChatRequest_toStringContainsFields() {
        ChatRequest r = new ChatRequest("conv-X", "hello world");
        assertTrue(r.toString().contains("conv-X"));
        assertTrue(r.toString().contains("hello world"));
    }
}