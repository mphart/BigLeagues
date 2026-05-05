package bigleagues.leagues.stream;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;

import jakarta.websocket.*;
import jakarta.websocket.server.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.data.crossstore.ChangeSetPersister.NotFoundException;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.github.f4b6a3.ulid.Ulid;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.PostConstruct;

import java.security.Key;

@Controller
@ServerEndpoint(value = "/league/{id}/stream/{sid}/data/{token}", decoders = {
        DataSocket.DataDecoder.class }, encoders = { DataSocket.DataEncoder.class })
public class DataSocket {

  private static final Logger logger = LoggerFactory.getLogger(DataSocket.class);
  private static final ObjectMapper mapper = new ObjectMapper();

  @Value("${stream.jwt.secret}")
  private String jwtSecretString;

  private static Key jwtSecretKey;

  @PostConstruct
  public void init() {
    jwtSecretKey = Keys.hmacShaKeyFor(java.util.Base64.getDecoder().decode(jwtSecretString));
  }

  private static final ConcurrentHashMap<Ulid, Set<Session>> sessions = new ConcurrentHashMap<>();
  private static final ConcurrentHashMap<Session, Ulid> sessionStreamMap = new ConcurrentHashMap<>();
  private static final ConcurrentHashMap<Ulid, Data> latestGameDataMap = new ConcurrentHashMap<>();

  public static void start_stream(Ulid id) {
    sessions.putIfAbsent(id, ConcurrentHashMap.newKeySet());
  }

  @OnOpen
  public void onOpen(Session session,
                     @PathParam("id") String leagueId,
                     @PathParam("sid") String streamId,
                     @PathParam("token") String token) {
    try {
      Claims claims = validateToken(token);

      String authorizedStreamId = claims.get("streamId", String.class);
      logger.info("Token streamId claim: {}, Requested streamId: {}", authorizedStreamId, streamId);

      if (!streamId.equals(authorizedStreamId)) {
        logger.warn("Token stream mismatch. Token authorized for {}, attempted to join {}", authorizedStreamId,
                streamId);
        closeSessionSafely(session, CloseReason.CloseCodes.VIOLATED_POLICY, "Unauthorized for this stream");
        return;
      }

      Ulid parsedStreamId = Ulid.from(streamId);
      Set<Session> ss = sessions.get(parsedStreamId);

      if (ss == null) {
        throw new NotFoundException();
      }

      ss.add(session);
      sessionStreamMap.put(session, parsedStreamId);

      Data welcomeMessage = new Data();
      welcomeMessage.setType(Data.Type.SYSTEM_WELCOME);
      welcomeMessage.setPayload(mapper.createObjectNode().put("sessionId", session.getId()));
      session.getAsyncRemote().sendObject(welcomeMessage);

      logger.info("Session {} (User: {}) connected to stream {}", session.getId(), claims.getSubject(), streamId);

      Data latestGameData = latestGameDataMap.get(parsedStreamId);
      if (latestGameData != null) {
        session.getAsyncRemote().sendObject(latestGameData);
      }

    } catch (io.jsonwebtoken.JwtException e) {
      logger.warn("Invalid or expired JWT provided for stream {}. Error: {}", streamId, e.getMessage());
      closeSessionSafely(session, CloseReason.CloseCodes.VIOLATED_POLICY, "Invalid token");
    } catch (IllegalArgumentException e) {
      logger.warn("Attempted to connect with invalid ULID: {}", streamId);
      closeSessionSafely(session, CloseReason.CloseCodes.CANNOT_ACCEPT, "Invalid Stream ID format");
    } catch (NotFoundException e) {
      logger.warn("Attempted to connect to non-existent stream: {}", streamId);
      closeSessionSafely(session, CloseReason.CloseCodes.CANNOT_ACCEPT, "Stream not found");
    }
  }

  @OnMessage
  public void onMessage(@PathParam("sid") String streamId, Session session, Data message) {
    try {
      Ulid parsedStreamId = Ulid.from(streamId);
      Set<Session> ss = sessions.get(parsedStreamId);

      if (ss == null) {
        throw new NotFoundException();
      }

      switch (message.getType()) {
        case CHAT:
        case GAME_DATA:
        case STREAM_START:
        case STREAM_STOP:
        case REF_ASSIGNMENTS:
        case TEAM_ASSIGNMENTS: {
          if (message.getType() == Data.Type.GAME_DATA) {
            latestGameDataMap.put(parsedStreamId, message);
          }
          for (Session s : ss) {
            if (s.isOpen() && !s.getId().equals(session.getId())) {
              s.getAsyncRemote().sendObject(message);
            }
          }
          break;
        }
        case WEBRTC_OFFER:
        case WEBRTC_ANSWER:
        case WEBRTC_ICE_CANDIDATE: {
          JsonNode payloadNode = message.getPayload();
          if (payloadNode == null || !payloadNode.isObject()) {
            logger.warn("WebRTC signaling payload missing/invalid from session {}", session.getId());
            break;
          }

          ObjectNode outgoingPayload = ((ObjectNode) payloadNode).deepCopy();
          outgoingPayload.put("senderSessionId", session.getId());

          Data outgoing = new Data();
          outgoing.setId(message.getId());
          outgoing.setType(message.getType());
          outgoing.setPayload(outgoingPayload);

          if (outgoingPayload.hasNonNull("targetSessionId")) {
            String targetId = outgoingPayload.get("targetSessionId").asText();
            boolean targetFound = false;

            for (Session s : ss) {
              if (s.isOpen() && s.getId().equals(targetId)) {
                s.getAsyncRemote().sendObject(outgoing);
                targetFound = true;
                break;
              }
            }
            if (!targetFound) {
              logger.debug("WebRTC target session {} not found in stream {}", targetId, streamId);
            }
          } else {
            for (Session s : ss) {
              if (s.isOpen() && !s.getId().equals(session.getId())) {
                s.getAsyncRemote().sendObject(outgoing);
              }
            }
          }
          break;
        }
        case JOIN: {
          ObjectNode joinPayload = mapper.createObjectNode();
          JsonNode incomingPayload = message.getPayload();
          if (incomingPayload != null && incomingPayload.isObject()) {
            joinPayload.setAll((ObjectNode) incomingPayload);
          }
          joinPayload.put("senderSessionId", session.getId());

          Data outgoing = new Data();
          outgoing.setId(message.getId());
          outgoing.setType(message.getType());
          outgoing.setPayload(joinPayload);

          for (Session s : ss) {
            if (s.isOpen() && !s.getId().equals(session.getId())) {
              s.getAsyncRemote().sendObject(outgoing);
            }
          }

          logger.debug("Relayed JOIN from session {} to {} peers", session.getId(), Math.max(ss.size() - 1, 0));
          break;
        }
        default: {
          logger.warn("Unimplemented message type received: {}", message.getType());
        }
      }
    } catch (NotFoundException e) {
      logger.error("Error routing message: Stream {} not found.", streamId);
      closeSessionSafely(session, CloseReason.CloseCodes.CANNOT_ACCEPT, "Not found");
    } catch (Exception e) {
      logger.error("Error routing message for stream {}", streamId, e);
    }
  }

  @OnClose
  public void onClose(Session session) {
    Ulid streamId = sessionStreamMap.remove(session);

    if (streamId != null) {
      Set<Session> ss = sessions.get(streamId);
      if (ss != null) {
        ss.remove(session);
        logger.info("Session {} disconnected from stream {}", session.getId(), streamId);

        if (ss.isEmpty()) {
          sessions.remove(streamId);
          latestGameDataMap.remove(streamId);
        }
      }
    }
  }

  @OnError
  public void onError(Session session, Throwable throwable) {
    logger.error("WebSocket Error on session {}", session.getId(), throwable);
  }

  private void closeSessionSafely(Session session, CloseReason.CloseCode code, String message) {
    try {
      if (session.isOpen()) {
        session.close(new CloseReason(code, message));
      }
    } catch (IOException e) {
      logger.error("Failed to close session cleanly", e);
    }
  }

  private Claims validateToken(String token) {
    return Jwts.parserBuilder()
            .setSigningKey(jwtSecretKey)
            .build()
            .parseClaimsJws(token)
            .getBody();
  }

  public static class DataDecoder implements Decoder.Text<Data> {
    @Override
    public Data decode(String s) throws DecodeException {
      try {
        return mapper.readValue(s, Data.class);
      } catch (Exception e) {
        throw new DecodeException(s, "Failed to decode JSON", e);
      }
    }

    @Override
    public boolean willDecode(String s) {
      return s != null;
    }

    @Override
    public void init(EndpointConfig config) {
    }

    @Override
    public void destroy() {
    }
  }

  public static class DataEncoder implements Encoder.Text<Data> {
    @Override
    public String encode(Data data) throws EncodeException {
      try {
        return mapper.writeValueAsString(data);
      } catch (Exception e) {
        throw new EncodeException(data, "Failed to encode object", e);
      }
    }

    @Override
    public void init(EndpointConfig config) {
    }

    @Override
    public void destroy() {
    }
  }

  @Schema(description = "Standard message envelope wrapper for all WebSocket communications.")
  public static class Data {

    public enum Type {
      CHAT,
      GAME_DATA,
      STREAM_START,
      REF_ASSIGNMENTS,
      TEAM_ASSIGNMENTS,
      SYSTEM_WELCOME,

      @JsonProperty("join")
      JOIN,

      @JsonProperty("offer")
      WEBRTC_OFFER,

      @JsonProperty("answer")
      WEBRTC_ANSWER,

      @JsonProperty("ice_candidate")
      WEBRTC_ICE_CANDIDATE,

      @JsonProperty("stop")
      STREAM_STOP
    }

    @Schema(description = "Globally unique, sortable ULID for this specific message.")
    @JsonSerialize(using = ToStringSerializer.class)
    @JsonDeserialize(using = UlidDeserializer.class)
    private Ulid id;

    private Type type;
    @JsonAlias("data")
    private JsonNode payload;

    public Data() {
    }

    public Ulid getId() {
      return id;
    }

    public void setId(Ulid id) {
      this.id = id;
    }

    public Type getType() {
      return type;
    }

    public void setType(Type type) {
      this.type = type;
    }

    public JsonNode getPayload() {
      return payload;
    }

    public void setPayload(JsonNode payload) {
      this.payload = payload;
    }

    public static class UlidDeserializer extends JsonDeserializer<Ulid> {
      @Override
      public Ulid deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        String ulidString = p.getValueAsString();
        return (ulidString == null || ulidString.trim().isEmpty()) ? null : Ulid.from(ulidString);
      }
    }

    @Schema(description = "Payload used for WebRTC SDP Offers and Answers.")
    public static class WebRtcSessionDescription {
      private String type;
      private String sdp;
      private String targetSessionId;
      private String senderSessionId;

      public String getType() {
        return type;
      }

      public void setType(String type) {
        this.type = type;
      }

      public String getSdp() {
        return sdp;
      }

      public void setSdp(String sdp) {
        this.sdp = sdp;
      }

      public String getTargetSessionId() {
        return targetSessionId;
      }

      public void setTargetSessionId(String targetSessionId) {
        this.targetSessionId = targetSessionId;
      }

      public String getSenderSessionId() {
        return senderSessionId;
      }

      public void setSenderSessionId(String senderSessionId) {
        this.senderSessionId = senderSessionId;
      }
    }

    @Schema(description = "Payload used for WebRTC ICE Candidates.")
    public static class WebRtcIceCandidate {
      private String candidate;
      private String sdpMid;
      private Integer sdpMLineIndex;
      private String targetSessionId;
      private String senderSessionId;

      public String getCandidate() {
        return candidate;
      }

      public void setCandidate(String candidate) {
        this.candidate = candidate;
      }

      public String getSdpMid() {
        return sdpMid;
      }

      public void setSdpMid(String sdpMid) {
        this.sdpMid = sdpMid;
      }

      public Integer getSdpMLineIndex() {
        return sdpMLineIndex;
      }

      public void setSdpMLineIndex(Integer sdpMLineIndex) {
        this.sdpMLineIndex = sdpMLineIndex;
      }

      public String getTargetSessionId() {
        return targetSessionId;
      }

      public void setTargetSessionId(String targetSessionId) {
        this.targetSessionId = targetSessionId;
      }

      public String getSenderSessionId() {
        return senderSessionId;
      }

      public void setSenderSessionId(String senderSessionId) {
        this.senderSessionId = senderSessionId;
      }
    }
  }
}