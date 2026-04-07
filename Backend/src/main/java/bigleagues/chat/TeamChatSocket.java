package bigleagues.chat;
/**
 * TeamChatSocket for Team chats.
 * @author Dylan Kramer
 */
import jakarta.websocket.*;
import jakarta.websocket.server.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Controller
@ServerEndpoint(value = "/chat/team/{teamId}", configurator = AuthHandshakeConfig.class)
public class TeamChatSocket {

    private static Map<Long, Map<Session, String>> teamSessionMap = new ConcurrentHashMap<>();
    private static Map<Long, Map<String, Session>> teamUsernameMap = new ConcurrentHashMap<>();

    private final Logger logger = LoggerFactory.getLogger(TeamChatSocket.class);

    @OnOpen
    public void onOpen(Session session, @PathParam("teamId") Long teamId) throws IOException {
        String username;
        try {
            //AUTH that protects anyone that isn't part of this team from chatting
            WebSocketAuth auth = SpringContext.getBean(WebSocketAuth.class);
            auth.requireTeamMembership(session, teamId);
            username = auth.requireUsername(session);
        } catch (RuntimeException e) {
            logger.warn("[TeamChat][onOpen] team={} auth failed: {}", teamId, e.getMessage());
            session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Unauthorized"));
            return;
        }

        logger.info("[TeamChat][onOpen] team={} user={}", teamId, username);

        teamSessionMap.computeIfAbsent(teamId, k -> new ConcurrentHashMap<>());
        teamUsernameMap.computeIfAbsent(teamId, k -> new ConcurrentHashMap<>());
        //NO duplicate sessions allowed; checks if that user is already in chat
        if (teamUsernameMap.get(teamId).containsKey(username)) {
            session.getBasicRemote().sendText("Username already connected to this team chat");
            session.close();
            return;
        }

        teamSessionMap.get(teamId).put(session, username);
        teamUsernameMap.get(teamId).put(username, session);
        //pulls chat history via repo
        String history = getChatHistory("TEAM", teamId);
        if (!history.isEmpty()) {
            sendToUser(teamId, username, history);
        }

        broadcast(teamId, "User " + username + " joined the team chat");
    }

    @OnMessage
    public void onMessage(Session session, @PathParam("teamId") Long teamId, String message) throws IOException {
        Map<Session, String> sessionMap = teamSessionMap.get(teamId);
        if (sessionMap == null) {
            session.close(new CloseReason(CloseReason.CloseCodes.UNEXPECTED_CONDITION, "Room not found"));
            return;
        }

        String username = sessionMap.get(session);
        if (username == null) {
            session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Unauthorized"));
            return;
        }

        logger.info("[TeamChat][onMessage] team={} user={} msg={}", teamId, username, message);

        if (message.startsWith("@")) {
            String[] parts = message.trim().split("\\s+", 2);
            if (parts.length < 2 || parts[0].length() <= 1) {
                sendToUser(teamId, username, "Invalid DM format. Use @username message");
                return;
            }
            String targetUser = parts[0].substring(1);
            String dm = parts[1].trim();
            if (!teamUsernameMap.get(teamId).containsKey(targetUser)) {
                sendToUser(teamId, username, "User not found: " + targetUser);
                return;
            }
            sendToUser(teamId, targetUser, "[DM from " + username + "]: " + dm);
            sendToUser(teamId, username, "[DM to " + targetUser + "]: " + dm);
            SpringContext.getBean(ChatMessageRepository.class)
                    .save(new ChatMessage("TEAM", teamId, username, dm, targetUser));
        } else {
            broadcast(teamId, username + ": " + message);
            SpringContext.getBean(ChatMessageRepository.class)
                    .save(new ChatMessage("TEAM", teamId, username, message));
        }
    }

    @OnClose
    public void onClose(Session session, @PathParam("teamId") Long teamId) {
        Map<Session, String> sessionMap = teamSessionMap.get(teamId);
        if (sessionMap == null) return;

        String username = sessionMap.remove(session);
        if (username == null) return;

        logger.info("[TeamChat][onClose] team={} user={}", teamId, username);

        Map<String, Session> usernameMap = teamUsernameMap.get(teamId);
        if (usernameMap != null) {
            usernameMap.remove(username);
        }

        broadcast(teamId, username + " left the team chat");
    }

    @OnError
    public void onError(Session session, @PathParam("teamId") Long teamId, Throwable throwable) {
        String username = teamSessionMap.getOrDefault(teamId, Map.of()).get(session);
        logger.error("[TeamChat][onError] team={} user={} error={}", teamId, username, throwable.getMessage());
    }

    private void sendToUser(Long teamId, String username, String message) {
        Session s = teamUsernameMap.getOrDefault(teamId, new ConcurrentHashMap<>()).get(username);
        if (s == null) return;
        try {
            s.getBasicRemote().sendText(message);
        } catch (IOException e) {
            logger.error("[TeamChat] sendToUser error: {}", e.getMessage());
        }
    }

    private void broadcast(Long teamId, String message) {
        Map<Session, String> sessions = teamSessionMap.getOrDefault(teamId, new ConcurrentHashMap<>());
        sessions.forEach((s, u) -> {
            try {
                s.getBasicRemote().sendText(message);
            } catch (IOException e) {
                logger.error("[TeamChat] broadcast error: {}", e.getMessage());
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