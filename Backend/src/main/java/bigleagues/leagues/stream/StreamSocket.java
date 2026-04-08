package bigleagues.leagues.stream;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.websocket.*;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.web.socket.server.standard.SpringConfigurator;

import com.github.f4b6a3.ulid.Ulid;

@Controller
@ServerEndpoint(value = "/league/{id}/stream/{sid}/video")
public class StreamSocket {

    private static final Logger logger = LoggerFactory.getLogger(StreamSocket.class);

    private static final ConcurrentHashMap<Ulid, Set<Session>> sessions = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Session, Ulid> sessionStreamMap = new ConcurrentHashMap<>();

    @OnOpen
    public void onOpen(Session session, @PathParam("id") String leagueId, @PathParam("sid") String streamId) {
        try {
            Ulid parsedStreamId = Ulid.from(streamId);
            
            Set<Session> ss = sessions.computeIfAbsent(parsedStreamId, k -> ConcurrentHashMap.newKeySet());
            ss.add(session);
            sessionStreamMap.put(session, parsedStreamId);
            
            logger.info("Session {} connected to VIDEO stream {}", session.getId(), streamId);
        } catch (IllegalArgumentException e) {
            closeSessionSafely(session, CloseReason.CloseCodes.CANNOT_ACCEPT, "Invalid Stream ID");
        }
    }

    @OnMessage
    public void onBinaryMessage(ByteBuffer frame, Session session, @PathParam("sid") String streamId) {
        try {
            Ulid parsedStreamId = Ulid.from(streamId);
            Set<Session> ss = sessions.get(parsedStreamId);

            if (ss != null) {
                for (Session s : ss) {
                    if (s.isOpen() && !s.getId().equals(session.getId())) {
                        s.getAsyncRemote().sendBinary(frame);
                    }
                }
            }
        } catch (Exception e) {
            logger.error("Error routing video frame for stream {}", streamId, e);
        }
    }

    @OnClose
    public void onClose(Session session) {
        Ulid streamId = sessionStreamMap.remove(session);
        if (streamId != null) {
            Set<Session> ss = sessions.get(streamId);
            if (ss != null) {
                ss.remove(session);
                if (ss.isEmpty()) {
                    sessions.remove(streamId);
                }
            }
        }
    }

    @OnError
    public void onError(Session session, Throwable throwable) {
        logger.error("Video WebSocket Error on session {}", session.getId(), throwable);
    }

    private void closeSessionSafely(Session session, CloseReason.CloseCode code, String message) {
        try {
            session.close(new CloseReason(code, message));
        } catch (IOException e) {
            logger.error("Failed to close session", e);
        }
    }
}
