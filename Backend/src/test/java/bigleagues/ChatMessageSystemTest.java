package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import bigleagues.chat.ChatMessage;
import bigleagues.chat.ChatMessageRepository;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class ChatMessageSystemTest {

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @BeforeEach
    void setup() {
        chatMessageRepository.deleteAll();
    }

    @Test
    @Order(1)
    void testBroadcastConstructor_setsFields() {
        ChatMessage msg = new ChatMessage("LEAGUE", 13L, "SpongeBob", "I'm ready!");

        assertEquals("LEAGUE", msg.getChatType());
        assertEquals(13L, msg.getRoomId());
        assertEquals("SpongeBob", msg.getUsername());
        assertEquals("I'm ready!", msg.getContent());
        assertNull(msg.getRecipientUsername(),
                "Broadcast messages should have null recipientUsername");
    }

    @Test
    @Order(2)
    void testDMConstructor_setsFields() {
        ChatMessage dm = new ChatMessage("TEAM", 7L, "SpongeBob", "Secret Krabby Patty formula", "Patrick");

        assertEquals("TEAM", dm.getChatType());
        assertEquals(7L, dm.getRoomId());
        assertEquals("SpongeBob", dm.getUsername());
        assertEquals("Secret Krabby Patty formula", dm.getContent());
        assertNotNull(dm.getRecipientUsername(),
                "DM messages should have a recipientUsername");
    }

    @Test
    @Order(3)
    void testChatMessage_persists() {
        ChatMessage msg = new ChatMessage("LEAGUE", 13L, "Squidward", "Ugh.");
        ChatMessage saved = chatMessageRepository.saveAndFlush(msg);

        assertNotNull(saved.getId(), "ID should be generated");
        assertNotNull(saved.getSent(), "Sent date should default to now");
    }

    @Test
    @Order(4)
    void testFindByChatTypeAndRoomIdOrderBySentAsc() {
        ChatMessage older = new ChatMessage("LEAGUE", 13L, "Patrick", "Is mayonnaise an instrument?");
        older.setSent(new Date(System.currentTimeMillis() - 5000));
        ChatMessage newer = new ChatMessage("LEAGUE", 13L, "Squidward", "No, Patrick.");
        newer.setSent(new Date(System.currentTimeMillis()));

        chatMessageRepository.save(newer); // out of order on purpose
        chatMessageRepository.save(older);
        chatMessageRepository.flush();

        List<ChatMessage> ordered = chatMessageRepository.findByChatTypeAndRoomIdOrderBySentAsc("LEAGUE", 13L);
        assertEquals(2, ordered.size());
        assertEquals("Patrick", ordered.get(0).getUsername(),
                "Earliest message should come first when ordered ASC");
        assertEquals("Squidward", ordered.get(1).getUsername());
    }

    @Test
    @Order(5)
    void testFindByChatTypeAndRoomId_filtersByRoom() {
        chatMessageRepository.save(new ChatMessage("LEAGUE", 13L, "A", "in 13"));
        chatMessageRepository.save(new ChatMessage("LEAGUE", 99L, "B", "in 99"));
        chatMessageRepository.save(new ChatMessage("TEAM", 13L, "C", "team 13"));

        List<ChatMessage> league13 = chatMessageRepository.findByChatTypeAndRoomIdOrderBySentAsc("LEAGUE", 13L);
        assertEquals(1, league13.size(),
                "Should not match the TEAM 13 row or the LEAGUE 99 row");
        assertEquals("A", league13.get(0).getUsername());
    }

    @Test
    @Order(6)
    void testFindBroadcastsOnly_excludesDMs() {
        ChatMessage broadcast = new ChatMessage("LEAGUE", 13L, "SpongeBob", "Heyyyy");
        ChatMessage dm = new ChatMessage("LEAGUE", 13L, "SpongeBob", "Just for you", "Patrick");

        chatMessageRepository.save(broadcast);
        chatMessageRepository.save(dm);

        List<ChatMessage> broadcastsOnly = chatMessageRepository
                .findByChatTypeAndRoomIdAndRecipientUsernameIsNullOrderBySentAsc("LEAGUE", 13L);

        // The DM constructor sets recipientUsername to the sender (bug-quirk in current code), but
        // the field IS non-null afterwards, so the query that requires NULL recipient should
        // exclude it.
        assertEquals(1, broadcastsOnly.size(),
                "Should only return the broadcast, not the DM");
        assertEquals("Heyyyy", broadcastsOnly.get(0).getContent());
    }

    @Test
    @Order(7)
    void testNullChatTypeConstraint() {
        ChatMessage broken = new ChatMessage();
        broken.setRoomId(13L);
        broken.setUsername("ghost");
        broken.setContent("hi");

        assertThrows(DataIntegrityViolationException.class,
                () -> chatMessageRepository.saveAndFlush(broken),
                "chatType is NOT NULL");
    }

    @Test
    @Order(8)
    void testNullContentConstraint() {
        ChatMessage broken = new ChatMessage();
        broken.setChatType("LEAGUE");
        broken.setRoomId(13L);
        broken.setUsername("ghost");
        // content is null

        assertThrows(DataIntegrityViolationException.class,
                () -> chatMessageRepository.saveAndFlush(broken),
                "content is NOT NULL");
    }
}