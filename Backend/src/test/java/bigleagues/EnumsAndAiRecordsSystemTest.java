package bigleagues;

import org.junit.jupiter.api.*;

import bigleagues.betting.BetStatus;
import bigleagues.betting.BetType;
import bigleagues.betting.StatDirection;
import bigleagues.ai.ChatRequest;
import bigleagues.ai.OllamaDto;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class EnumsAndAiRecordsSystemTest {

    // ---------- Enum coverage ----------

    @Test
    @Order(1)
    void testBetType_valuesAndValueOf() {
        assertEquals(2, BetType.values().length);
        assertEquals(BetType.TEAM_WIN, BetType.valueOf("TEAM_WIN"));
        assertEquals(BetType.PLAYER_STAT, BetType.valueOf("PLAYER_STAT"));
    }

    @Test
    @Order(2)
    void testBetType_invalidThrows() {
        assertThrows(IllegalArgumentException.class, () -> BetType.valueOf("NOT_REAL"));
    }

    @Test
    @Order(3)
    void testBetStatus_valuesAndValueOf() {
        assertEquals(3, BetStatus.values().length);
        assertNotNull(BetStatus.valueOf("PENDING"));
        assertNotNull(BetStatus.valueOf("WON"));
        assertNotNull(BetStatus.valueOf("LOST"));
    }

    @Test
    @Order(4)
    void testBetStatus_ordering() {
        // PENDING is the default placement state, then WON/LOST are terminal
        assertTrue(BetStatus.PENDING.ordinal() < BetStatus.WON.ordinal()
                || BetStatus.PENDING.ordinal() < BetStatus.LOST.ordinal(),
                "PENDING should come before terminal states");
    }

    @Test
    @Order(5)
    void testStatDirection_valuesAndValueOf() {
        assertEquals(2, StatDirection.values().length);
        assertEquals(StatDirection.OVER, StatDirection.valueOf("OVER"));
        assertEquals(StatDirection.UNDER, StatDirection.valueOf("UNDER"));
    }

    @Test
    @Order(6)
    void testStatDirection_invalidThrows() {
        assertThrows(IllegalArgumentException.class, () -> StatDirection.valueOf("SIDEWAYS"));
    }

    // ---------- ChatRequest record ----------

    @Test
    @Order(7)
    void testChatRequest_accessors() {
        ChatRequest req = new ChatRequest("conv-123", "hello world");
        assertEquals("conv-123", req.conversationId());
        assertEquals("hello world", req.message());
    }

    @Test
    @Order(8)
    void testChatRequest_equalityAndHash() {
        ChatRequest a = new ChatRequest("c1", "m1");
        ChatRequest b = new ChatRequest("c1", "m1");
        ChatRequest c = new ChatRequest("c1", "different");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
    }

    @Test
    @Order(9)
    void testChatRequest_toStringNotEmpty() {
        ChatRequest req = new ChatRequest("c1", "hello");
        assertNotNull(req.toString());
        assertFalse(req.toString().isEmpty());
    }

    // ---------- OllamaDto records ----------

    @Test
    @Order(10)
    void testOllamaDto_messageRecord() {
        OllamaDto.Message m = new OllamaDto.Message("user", "hi");
        assertEquals("user", m.role());
        assertEquals("hi", m.content());
    }

    @Test
    @Order(11)
    void testOllamaDto_chatRequestRecord() {
        OllamaDto.Message m = new OllamaDto.Message("user", "hello");
        OllamaDto.ChatRequest req = new OllamaDto.ChatRequest(
                "llama3.2", List.of(m), true);

        assertEquals("llama3.2", req.model());
        assertEquals(1, req.messages().size());
        assertEquals("hello", req.messages().get(0).content());
        assertTrue(req.stream());
    }

    @Test
    @Order(12)
    void testOllamaDto_chatResponseRecord() {
        OllamaDto.Message msg = new OllamaDto.Message("assistant", "answer");
        OllamaDto.ChatResponse resp = new OllamaDto.ChatResponse(
                "llama3.2", msg, false);

        assertEquals("llama3.2", resp.model());
        assertEquals("answer", resp.message().content());
        assertFalse(resp.done());
    }

    @Test
    @Order(13)
    void testOllamaDto_chatResponse_done() {
        OllamaDto.ChatResponse done = new OllamaDto.ChatResponse(
                "llama3.2", null, true);
        assertTrue(done.done());
        assertNull(done.message(), "Final 'done' frame may carry a null message");
    }

    @Test
    @Order(14)
    void testOllamaDto_recordEqualityAcrossInstances() {
        OllamaDto.Message a = new OllamaDto.Message("user", "x");
        OllamaDto.Message b = new OllamaDto.Message("user", "x");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}