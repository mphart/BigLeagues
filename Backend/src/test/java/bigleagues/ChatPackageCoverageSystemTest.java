package bigleagues;

import bigleagues.admin.keys.KeyEntity;
import bigleagues.admin.keys.KeyService;
import bigleagues.auth.AccessToken;
import bigleagues.chat.AuthHandshakeConfig;
import bigleagues.chat.ChatMessage;
import bigleagues.chat.ChatMessageRepository;
import bigleagues.chat.LeagueChatSocket;
import bigleagues.chat.SpringContext;
import bigleagues.chat.TeamChatSocket;
import bigleagues.chat.WebSocketAuth;
import bigleagues.chat.WebSocketConfig;
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueMember;
import bigleagues.leagues.LeagueMemberRepository;
import bigleagues.leagues.LeagueRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import jakarta.websocket.CloseReason;
import jakarta.websocket.RemoteEndpoint;
import jakarta.websocket.Session;
import jakarta.websocket.HandshakeResponse;
import jakarta.websocket.server.HandshakeRequest;
import jakarta.websocket.server.ServerEndpointConfig;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.socket.server.standard.ServerEndpointExporter;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ChatPackageCoverageSystemTest {

    @Autowired private UserRepository userRepository;
    @Autowired private LeagueRepository leagueRepository;
    @Autowired private LeagueMemberRepository leagueMemberRepository;
    @Autowired private ChatMessageRepository chatMessageRepository;
    @Autowired private KeyService keyService;
    @Autowired private WebSocketAuth webSocketAuth;
    @Autowired private WebSocketConfig webSocketConfig;

    private User member;
    private User outsider;
    private League league;

    @org.junit.jupiter.api.BeforeEach
    void setupOnce() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        member = userRepository.saveAndFlush(makeUser("Chat_Member_" + suffix, "cm" + suffix + "@x.com"));
        outsider = userRepository.saveAndFlush(makeUser("Chat_Outsider_" + suffix, "co" + suffix + "@x.com"));

        league = new League();
        league.setName("Chat League " + suffix);
        league.setSport("Soccer");
        league.setZipcode(50010);
        league.setState("IA");
        league.setCommissioner(member);
        league.setCreatedBy(member);
        league = leagueRepository.saveAndFlush(league);

        LeagueMember lm = new LeagueMember();
        lm.setLeague(league);
        lm.setUser(member);
        lm.setPermissions(0L);
        leagueMemberRepository.saveAndFlush(lm);
    }

    private User makeUser(String username, String email) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setName(username);
        u.setZipcode(50010);
        u.setState("IA");
        u.setPermissions(0L);
        u.setIfActive(true);
        return u;
    }

    private String bearer(User u) {
        KeyEntity active = keyService.getActiveKey("accessToken");
        AccessToken tok = new AccessToken(u.getId(), 0L, active);
        return "Bearer " + tok.toBase64String();
    }

    /** Build a mocked Session whose userProperties contains the given bearer token. */
    private Session mockSession(String authHeader, RemoteEndpoint.Basic remote) throws IOException {
        Session s = mock(Session.class);
        Map<String, Object> props = new HashMap<>();
        if (authHeader != null) props.put("Authorization", authHeader);
        when(s.getUserProperties()).thenReturn(props);
        when(s.getBasicRemote()).thenReturn(remote);
        return s;
    }

    // ------------------ AuthHandshakeConfig ------------------

    @Test @Order(1)
    void authHandshakeConfig_copiesAuthorizationHeader() {
        AuthHandshakeConfig cfg = new AuthHandshakeConfig();
        ServerEndpointConfig endpointConfig = mock(ServerEndpointConfig.class);
        Map<String, Object> props = new HashMap<>();
        when(endpointConfig.getUserProperties()).thenReturn(props);

        HandshakeRequest req = mock(HandshakeRequest.class);
        when(req.getHeaders()).thenReturn(Map.of("Authorization", List.of("Bearer abc")));
        HandshakeResponse resp = mock(HandshakeResponse.class);

        cfg.modifyHandshake(endpointConfig, req, resp);
        assertEquals("Bearer abc", props.get("Authorization"));
    }

    @Test @Order(2)
    void authHandshakeConfig_missingAuthHeader_noOp() {
        AuthHandshakeConfig cfg = new AuthHandshakeConfig();
        ServerEndpointConfig endpointConfig = mock(ServerEndpointConfig.class);
        Map<String, Object> props = new HashMap<>();
        when(endpointConfig.getUserProperties()).thenReturn(props);

        HandshakeRequest req = mock(HandshakeRequest.class);
        when(req.getHeaders()).thenReturn(Map.of());
        HandshakeResponse resp = mock(HandshakeResponse.class);

        cfg.modifyHandshake(endpointConfig, req, resp);
        assertFalse(props.containsKey("Authorization"));
    }

    @Test @Order(3)
    void authHandshakeConfig_emptyAuthList_noOp() {
        AuthHandshakeConfig cfg = new AuthHandshakeConfig();
        ServerEndpointConfig endpointConfig = mock(ServerEndpointConfig.class);
        Map<String, Object> props = new HashMap<>();
        when(endpointConfig.getUserProperties()).thenReturn(props);

        HandshakeRequest req = mock(HandshakeRequest.class);
        when(req.getHeaders()).thenReturn(Map.of("Authorization", List.of()));
        HandshakeResponse resp = mock(HandshakeResponse.class);

        cfg.modifyHandshake(endpointConfig, req, resp);
        assertFalse(props.containsKey("Authorization"));
    }

    // ------------------ SpringContext ------------------

    @Test @Order(10)
    void springContext_getBean_returnsLiveBean() {
        WebSocketAuth bean = SpringContext.getBean(WebSocketAuth.class);
        assertNotNull(bean);
    }

    @Test @Order(11)
    void springContext_getBean_returnsRepositoryBean() {
        ChatMessageRepository repo = SpringContext.getBean(ChatMessageRepository.class);
        assertNotNull(repo);
    }

    // ------------------ WebSocketAuth ------------------

    @Test @Order(20)
    void webSocketAuth_requireUser_returnsUser() throws IOException {
        Session s = mockSession(bearer(member), mock(RemoteEndpoint.Basic.class));
        User u = webSocketAuth.requireUser(s);
        assertEquals(member.getId(), u.getId());
    }

    @Test @Order(21)
    void webSocketAuth_requireUsername_returnsUsername() throws IOException {
        Session s = mockSession(bearer(member), mock(RemoteEndpoint.Basic.class));
        assertEquals(member.getUsername(), webSocketAuth.requireUsername(s));
    }

    @Test @Order(22)
    void webSocketAuth_requireLeagueMembership_passesForMember() throws IOException {
        Session s = mockSession(bearer(member), mock(RemoteEndpoint.Basic.class));
        assertDoesNotThrow(() -> webSocketAuth.requireLeagueMembership(s, league.getId()));
    }

    @Test @Order(23)
    void webSocketAuth_requireLeagueMembership_throwsForNonMember() throws IOException {
        Session s = mockSession(bearer(outsider), mock(RemoteEndpoint.Basic.class));
        assertThrows(SecurityException.class,
                () -> webSocketAuth.requireLeagueMembership(s, league.getId()));
    }

    // ------------------ WebSocketConfig ------------------

    @Test @Order(30)
    void webSocketConfig_exposesServerEndpointExporter() {
        ServerEndpointExporter exporter = webSocketConfig.serverEndpointExporter();
        assertNotNull(exporter);
    }

    // ------------------ ChatMessage entity ------------------

    @Test @Order(40)
    void chatMessage_broadcastConstructor() {
        ChatMessage m = new ChatMessage("LEAGUE", 7L, "alice", "hello");
        assertEquals("LEAGUE", m.getChatType());
        assertEquals(7L, m.getRoomId());
        assertEquals("alice", m.getUsername());
        assertEquals("hello", m.getContent());
        assertNull(m.getRecipientUsername());
    }

    @Test @Order(41)
    void chatMessage_dmConstructor() {
        ChatMessage m = new ChatMessage("TEAM", 8L, "alice", "hi", "bob");
        assertEquals("TEAM", m.getChatType());
        assertEquals(8L, m.getRoomId());
        assertEquals("hi", m.getContent());
        // Note: existing constructor copies username into recipientUsername field
        assertEquals("alice", m.getRecipientUsername());
    }

    @Test @Order(42)
    void chatMessage_settersAndPersistence() {
        ChatMessage m = new ChatMessage("LEAGUE", league.getId(), member.getUsername(), "test msg");
        m.setRecipientUsername(null);
        ChatMessage saved = chatMessageRepository.saveAndFlush(m);
        assertNotNull(saved.getId());
        assertNotNull(saved.getSent());
    }

    @Test @Order(43)
    void chatMessage_repositoryFindersWork() {
        ChatMessage m = new ChatMessage("LEAGUE", league.getId(), member.getUsername(), "another");
        chatMessageRepository.saveAndFlush(m);

        List<ChatMessage> byRoom = chatMessageRepository
                .findByChatTypeAndRoomIdOrderBySentAsc("LEAGUE", league.getId());
        assertFalse(byRoom.isEmpty());

        List<ChatMessage> broadcasts = chatMessageRepository
                .findByChatTypeAndRoomIdAndRecipientUsernameIsNullOrderBySentAsc("LEAGUE", league.getId());
        assertFalse(broadcasts.isEmpty());
    }

    // ------------------ LeagueChatSocket ------------------

    @Test @Order(60)
    void leagueChatSocket_onOpen_unauthorizedClosesSession() throws IOException {
        LeagueChatSocket socket = new LeagueChatSocket();
        long uniqueLeagueId = -777_001L;
        // Missing Authorization → requireLeagueMembership throws → close
        Session s = mockSession(null, mock(RemoteEndpoint.Basic.class));
        socket.onOpen(s, uniqueLeagueId);
        verify(s, atLeastOnce()).close(any(CloseReason.class));
    }

    @Test @Order(61)
    void leagueChatSocket_onOpen_happyPath_admitsMember() throws IOException {
        LeagueChatSocket socket = new LeagueChatSocket();
        RemoteEndpoint.Basic remote = mock(RemoteEndpoint.Basic.class);
        Session s = mockSession(bearer(member), remote);
        socket.onOpen(s, league.getId());
        // Member should not have been kicked
        verify(s, never()).close(any(CloseReason.class));
        // A "joined" broadcast should have been sent at least once
        verify(remote, atLeastOnce()).sendText(anyString());
        // Drain so other tests don't see this session
        socket.onClose(s, league.getId());
    }

    @Test @Order(62)
    void leagueChatSocket_onOpen_duplicateUsername_isClosed() throws IOException {
        LeagueChatSocket socket = new LeagueChatSocket();
        long uniqueLeagueId = league.getId();
        RemoteEndpoint.Basic remote1 = mock(RemoteEndpoint.Basic.class);
        Session s1 = mockSession(bearer(member), remote1);
        socket.onOpen(s1, uniqueLeagueId);

        RemoteEndpoint.Basic remote2 = mock(RemoteEndpoint.Basic.class);
        Session s2 = mockSession(bearer(member), remote2);
        socket.onOpen(s2, uniqueLeagueId);
        verify(s2, atLeastOnce()).close();

        socket.onClose(s1, uniqueLeagueId);
    }

    @Test @Order(63)
    void leagueChatSocket_onMessage_broadcast_andDmFlow() throws IOException {
        LeagueChatSocket socket = new LeagueChatSocket();
        long uniqueLeagueId = league.getId();
        RemoteEndpoint.Basic remote = mock(RemoteEndpoint.Basic.class);
        Session s = mockSession(bearer(member), remote);
        socket.onOpen(s, uniqueLeagueId);

        // broadcast path
        socket.onMessage(s, uniqueLeagueId, "hello world");

        // DM with bad format
        socket.onMessage(s, uniqueLeagueId, "@");
        socket.onMessage(s, uniqueLeagueId, "@onlytarget");

        // DM to unknown user
        socket.onMessage(s, uniqueLeagueId, "@nobody hi there");

        // DM to self (we are the only connected user)
        socket.onMessage(s, uniqueLeagueId, "@" + member.getUsername() + " self DM");

        // At least the broadcast and DM-related sends fire
        verify(remote, atLeast(2)).sendText(anyString());

        socket.onClose(s, uniqueLeagueId);
    }

    @Test @Order(64)
    void leagueChatSocket_onMessage_unknownRoom_closesSession() throws IOException {
        LeagueChatSocket socket = new LeagueChatSocket();
        long unknownLeagueId = -987_654_321L;
        Session s = mockSession(bearer(member), mock(RemoteEndpoint.Basic.class));
        socket.onMessage(s, unknownLeagueId, "ignored");
        verify(s, atLeastOnce()).close(any(CloseReason.class));
    }

    @Test @Order(65)
    void leagueChatSocket_onError_doesNotThrow() {
        LeagueChatSocket socket = new LeagueChatSocket();
        Session s = mock(Session.class);
        assertDoesNotThrow(() ->
                socket.onError(s, league.getId(), new RuntimeException("boom")));
    }

    @Test @Order(66)
    void leagueChatSocket_onClose_unknownRoom_isNoOp() {
        LeagueChatSocket socket = new LeagueChatSocket();
        Session s = mock(Session.class);
        assertDoesNotThrow(() -> socket.onClose(s, -111_222L));
    }

    // ------------------ TeamChatSocket ------------------

    @Test @Order(80)
    void teamChatSocket_onOpen_unauthorizedClosesSession() throws IOException {
        TeamChatSocket socket = new TeamChatSocket();
        Session s = mockSession(null, mock(RemoteEndpoint.Basic.class));
        socket.onOpen(s, -555_001L);
        verify(s, atLeastOnce()).close(any(CloseReason.class));
    }

    @Test @Order(81)
    void teamChatSocket_onOpen_happyPath() throws IOException {
        TeamChatSocket socket = new TeamChatSocket();
        long uniqueTeamId = -555_100L;
        RemoteEndpoint.Basic remote = mock(RemoteEndpoint.Basic.class);
        Session s = mockSession(bearer(member), remote);
        socket.onOpen(s, uniqueTeamId);
        verify(s, never()).close(any(CloseReason.class));
        verify(remote, atLeastOnce()).sendText(anyString());
        socket.onClose(s, uniqueTeamId);
    }

    @Test @Order(82)
    void teamChatSocket_onOpen_duplicateUsername_closed() throws IOException {
        TeamChatSocket socket = new TeamChatSocket();
        long uniqueTeamId = -555_200L;
        RemoteEndpoint.Basic remote1 = mock(RemoteEndpoint.Basic.class);
        Session s1 = mockSession(bearer(member), remote1);
        socket.onOpen(s1, uniqueTeamId);

        Session s2 = mockSession(bearer(member), mock(RemoteEndpoint.Basic.class));
        socket.onOpen(s2, uniqueTeamId);
        verify(s2, atLeastOnce()).close();

        socket.onClose(s1, uniqueTeamId);
    }

    @Test @Order(83)
    void teamChatSocket_onMessage_broadcast_andDmFlow() throws IOException {
        TeamChatSocket socket = new TeamChatSocket();
        long uniqueTeamId = -555_300L;
        RemoteEndpoint.Basic remote = mock(RemoteEndpoint.Basic.class);
        Session s = mockSession(bearer(member), remote);
        socket.onOpen(s, uniqueTeamId);

        socket.onMessage(s, uniqueTeamId, "team broadcast");
        socket.onMessage(s, uniqueTeamId, "@");
        socket.onMessage(s, uniqueTeamId, "@phantom hi");
        socket.onMessage(s, uniqueTeamId, "@" + member.getUsername() + " self DM");

        verify(remote, atLeast(2)).sendText(anyString());
        socket.onClose(s, uniqueTeamId);
    }

    @Test @Order(84)
    void teamChatSocket_onMessage_unknownRoom_closesSession() throws IOException {
        TeamChatSocket socket = new TeamChatSocket();
        Session s = mockSession(bearer(member), mock(RemoteEndpoint.Basic.class));
        socket.onMessage(s, -1L, "ignored");
        verify(s, atLeastOnce()).close(any(CloseReason.class));
    }

    @Test @Order(85)
    void teamChatSocket_onError_doesNotThrow() {
        TeamChatSocket socket = new TeamChatSocket();
        Session s = mock(Session.class);
        assertDoesNotThrow(() -> socket.onError(s, 1L, new RuntimeException("oops")));
    }

    @Test @Order(86)
    void teamChatSocket_onClose_unknownRoom_isNoOp() {
        TeamChatSocket socket = new TeamChatSocket();
        Session s = mock(Session.class);
        assertDoesNotThrow(() -> socket.onClose(s, -222_333L));
    }
}