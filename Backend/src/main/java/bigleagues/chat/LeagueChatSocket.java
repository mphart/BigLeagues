package bigleagues.chat;
/**
 * LeagueChatSocket for chatting across the league
 * @author Dylan Kramer
 */
import jakarta.websocket.*;
import jakarta.websocket.server.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestHeader;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Controller
@ServerEndpoint(value = "/chat/league/{leagueId}", configurator = AuthHandshakeConfig.class)
public class LeagueChatSocket {

    private static Map<Long, Map<Session, String>> leagueSessionMap = new ConcurrentHashMap<>();
    private static Map<Long, Map<String, Session>> leagueUsernameMap = new ConcurrentHashMap<>();

    private final Logger logger = LoggerFactory.getLogger(LeagueChatSocket.class);

    @OnOpen
    public void onOpen(Session session, @PathParam("leagueId") Long leagueId) throws IOException {
        String username;
        try {
            //Websocket auth to make sure user is actually in the league before allowing chats
            WebSocketAuth auth = SpringContext.getBean(WebSocketAuth.class);
            auth.requireLeagueMembership(session, leagueId);
            username = auth.requireUsername(session);
        } catch (RuntimeException e) {
            logger.warn("[LeagueChat][onOpen] league={} auth failed: {}", leagueId, e.getMessage());
            session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Unauthorized"));
            return;
        }

        logger.info("[LeagueChat][onOpen] league={} user={}", leagueId, username);

        leagueSessionMap.computeIfAbsent(leagueId, k -> new ConcurrentHashMap<>());
        leagueUsernameMap.computeIfAbsent(leagueId, k -> new ConcurrentHashMap<>());

        if (leagueUsernameMap.get(leagueId).containsKey(username)) {
            session.getBasicRemote().sendText("Username already connected to this league chat");
            session.close();
            return;
        }

        leagueSessionMap.get(leagueId).put(session, username);
        leagueUsernameMap.get(leagueId).put(username, session);

        String history = getChatHistory("LEAGUE", leagueId);
        if (!history.isEmpty()) {
            sendToUser(leagueId, username, history);
        }

        broadcast(leagueId, "User " + username + " joined the league chat");
    }

    @OnMessage
    public void onMessage(Session session, @PathParam("leagueId") Long leagueId, String message) throws IOException {
        Map<Session, String> sessionMap = leagueSessionMap.get(leagueId);
        if (sessionMap == null) {
            session.close(new CloseReason(CloseReason.CloseCodes.UNEXPECTED_CONDITION, "Room not found"));
            return;
        }

        String username = sessionMap.get(session);
        if (username == null) {
            session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Unauthorized"));
            return;
        }

        logger.info("[LeagueChat][onMessage] league={} user={} msg={}", leagueId, username, message);

        if (message.startsWith("@")) {
            String[] parts = message.trim().split("\\s+", 2);
            if (parts.length < 2 || parts[0].length() <= 1) {
                sendToUser(leagueId, username, "Invalid DM format. Use @username message");
                return;
            }
            String targetUser = parts[0].substring(1);
            String dm = parts[1].trim();
            if (!leagueUsernameMap.get(leagueId).containsKey(targetUser)) {
                sendToUser(leagueId, username, "User not found: " + targetUser);
                return;
            }
            sendToUser(leagueId, targetUser, "[DM from " + username + "]: " + dm);
            sendToUser(leagueId, username, "[DM to " + targetUser + "]: " + dm);
            SpringContext.getBean(ChatMessageRepository.class)
                    .save(new ChatMessage("LEAGUE", leagueId, username, dm, targetUser));
        } else {
            broadcast(leagueId, username + ": " + message);
            SpringContext.getBean(ChatMessageRepository.class)
                    .save(new ChatMessage("LEAGUE", leagueId, username, message));
        }
    }

    @OnClose
    public void onClose(Session session, @PathParam("leagueId") Long leagueId) {
        Map<Session, String> sessionMap = leagueSessionMap.get(leagueId);
        if (sessionMap == null) return;

        String username = sessionMap.remove(session);
        if (username == null) return;

        logger.info("[LeagueChat][onClose] league={} user={}", leagueId, username);

        Map<String, Session> usernameMap = leagueUsernameMap.get(leagueId);
        if (usernameMap != null) {
            usernameMap.remove(username);
        }

        broadcast(leagueId, username + " left the league chat");
    }

    @OnError
    public void onError(Session session, @PathParam("leagueId") Long leagueId, Throwable throwable) {
        String username = leagueSessionMap.getOrDefault(leagueId, Map.of()).get(session);
        logger.error("[LeagueChat][onError] league={} user={} error={}", leagueId, username, throwable.getMessage());
    }

    private void sendToUser(Long leagueId, String username, String message) {
        Session s = leagueUsernameMap.getOrDefault(leagueId, new ConcurrentHashMap<>()).get(username);
        if (s == null) return;
        try {
            s.getBasicRemote().sendText(message);
        } catch (IOException e) {
            logger.error("[LeagueChat] sendToUser error: {}", e.getMessage());
        }
    }

    private void broadcast(Long leagueId, String message) {
        Map<Session, String> sessions = leagueSessionMap.getOrDefault(leagueId, new ConcurrentHashMap<>());
        sessions.forEach((s, u) -> {
            try {
                s.getBasicRemote().sendText(message);
            } catch (IOException e) {
                logger.error("[LeagueChat] broadcast error: {}", e.getMessage());
            }
        });
    }

    private String getChatHistory(String chatType, Long roomId) {
        List<ChatMessage> messages = SpringContext.getBean(ChatMessageRepository.class)
                .findByChatTypeAndRoomIdAndRecipientUsernameIsNullOrderBySentAsc(chatType, roomId);
        if (messages == null || messages.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (ChatMessage m : messages) {
            sb.append(m.getUsername()).append(": ").append(m.getContent()).append("\n");
        }
        return sb.toString();
    }
}