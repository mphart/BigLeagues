package bigleagues.leagues.stream;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;

import jakarta.websocket.*;
import jakarta.websocket.server.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.web.socket.server.standard.SpringConfigurator;
import org.springframework.data.crossstore.ChangeSetPersister.NotFoundException;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.github.f4b6a3.ulid.Ulid;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * WebSocket Controller for handling live, bidirectional data streaming for
 * leagues and matches.
 * Uses Jakarta WebSockets integrated with Spring Boot via
 * {@link SpringConfigurator}.
 */
@Controller
@ServerEndpoint(value = "/league/{id}/stream/{sid}/data", decoders = { DataSocket.DataDecoder.class }, encoders = { DataSocket.DataEncoder.class })
public class DataSocket {

  private static final Logger logger = LoggerFactory.getLogger(DataSocket.class);
  private static final ObjectMapper mapper = new ObjectMapper();

  private static final ConcurrentHashMap<Ulid, Set<Session>> sessions = new ConcurrentHashMap<>();
  private static final ConcurrentHashMap<Session, Ulid> sessionStreamMap = new ConcurrentHashMap<>();
  private static final ConcurrentHashMap<Ulid, Data> latestGameDataMap = new ConcurrentHashMap<>();

  public static void start_stream(Ulid id) {
    sessions.put(id, new HashSet<Session>());
  }

  /**
   * Triggered when a new client successfully establishes a WebSocket connection.
   *
   * @param session  The underlying Jakarta WebSocket session for the user.
   * @param leagueId The ID of the league from the URI path.
   * @param streamId The ULID of the specific stream from the URI path.
   */
  @OnOpen
  public void onOpen(Session session, @PathParam("id") String leagueId, @PathParam("sid") String streamId) {
    try {
      Ulid parsedStreamId = Ulid.from(streamId);

      Set<Session> ss = sessions.get(parsedStreamId);
      if (ss == null) {
        throw new NotFoundException();
      }

      ss.add(session);
      sessionStreamMap.put(session, parsedStreamId);
      logger.info("Session {} connected to stream {}", session.getId(), streamId);
      Data latestGameData = latestGameDataMap.get(parsedStreamId);
      if (latestGameData != null) {
        session.getAsyncRemote().sendObject(latestGameData);
      }

    } catch (IllegalArgumentException e) {
      logger.warn("Attempted to connect with invalid ULID: {}", streamId);
      closeSessionSafely(session, CloseReason.CloseCodes.CANNOT_ACCEPT, "Invalid Stream ID format");
    } catch (NotFoundException e) {
      logger.warn("Attempted to connect to non-existent stream: {}", streamId);
      closeSessionSafely(session, CloseReason.CloseCodes.CANNOT_ACCEPT, "Stream not found");
    }
  }

  /**
   * Triggered when the server receives a new {@link Data} payload from a client.
   *
   * @param streamId The ULID of the stream this message belongs to.
   * @param session  The session of the user sending the message.
   * @param message  The strictly-typed Data envelope parsed automatically by
   *                 {@link DataDecoder}.
   */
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
        default: {
          throw new Exception("Unimplemented message type: " + message.getType());
        }
      }
    } catch (NotFoundException e) {
      logger.error("Error routing message: Stream {} not found.", streamId);
      closeSessionSafely(session, CloseReason.CloseCodes.CANNOT_ACCEPT, "Not found");
    } catch (Exception e) {
      logger.error("Error routing message for stream {}", streamId, e);
    }
  }

  /**
   * Triggered when a WebSocket connection drops or is closed intentionally.
   *
   * @param session The session that was closed.
   */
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

  /**
   * Triggered when an underlying WebSocket protocol error occurs.
   *
   * @param session   The affected session.
   * @param throwable The exception thrown by the container.
   */
  @OnError
  public void onError(Session session, Throwable throwable) {
    logger.error("WebSocket Error on session {}", session.getId(), throwable);
  }

  /** Helper to safely close a session and log the action. */
  private void closeSessionSafely(Session session, CloseReason.CloseCode code, String message) {
    try {
      session.close(new CloseReason(code, message));
    } catch (IOException e) {
      logger.error("Failed to close session cleanly", e);
    }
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

  /**
   * The master envelope for all bidirectional WebSocket communication.
   */
  @Schema(description = "Standard message envelope wrapper for all WebSocket communications.")
  public static class Data {

    @Schema(description = "Defines the routing logic and expected inner payload structure.")
    public enum Type {
      CHAT, GAME_DATA, STREAM_START, REF_ASSIGNMENTS, TEAM_ASSIGNMENTS
    }

    @Schema(description = "Globally unique, sortable ULID for this specific message.", example = "01ARZ3NDEKTSV4RRFFQ69G5FAV", type = "string")
    @JsonSerialize(using = ToStringSerializer.class)
    @JsonDeserialize(using = UlidDeserializer.class)
    private Ulid id;

    @Schema(description = "The type of data contained within the payload.")
    private Type type;

    @Schema(description = "The dynamic JSON payload, structured according to the specified Type.")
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

    /** Custom Deserializer for Jackson to read ULID strings from JSON. */
    public static class UlidDeserializer extends JsonDeserializer<Ulid> {
      @Override
      public Ulid deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        String ulidString = p.getValueAsString();
        return (ulidString == null || ulidString.trim().isEmpty()) ? null : Ulid.from(ulidString);
      }
    }

    // --- Specific Payload Objects ---

    @Schema(description = "Payload used when Type is CHAT.")
    public static class ChatMessage {
      @Schema(description = "The username or display name of the sender.", example = "BigLeaguesFan99")
      private String sender;

      @Schema(description = "The raw text content of the message.", example = "What a play!")
      private String content;

      public ChatMessage() {
      }

      public String getSender() {
        return sender;
      }

      public void setSender(String sender) {
        this.sender = sender;
      }

      public String getContent() {
        return content;
      }

      public void setContent(String content) {
        this.content = content;
      }
    }

    @Schema(description = "Payload used when Type is GAME_DATA. Uses a flexible map to capture arbitrary game state properties.")
    public static class GameData {
      @Schema(description = "Dynamic map of game states. Keys could include 'homeScore', 'awayScore', 'period', 'clock', etc.")
      private Map<String, Object> properties = new HashMap<>();

      public GameData() {
      }

      @JsonAnyGetter
      public Map<String, Object> getProperties() {
        return properties;
      }

      @JsonAnySetter
      public void setProperty(String key, Object value) {
        properties.put(key, value);
      }
    }

    @Schema(description = "Payload used when Type is STREAM_START. Broadcasts connection details to waiting clients.")
    public static class StreamStart {
      @Schema(description = "The endpoint or stream key URL to begin receiving media.", example = "rtmp://live.bigleagues.com/nba/123")
      private String url;

      @Schema(description = "Epoch timestamp (milliseconds) representing the exact start time.", example = "1694523100000")
      private long timestampEpochMs;

      public StreamStart() {
      }

      public String getUrl() {
        return url;
      }

      public void setUrl(String url) {
        this.url = url;
      }

      public long getTimestampEpochMs() {
        return timestampEpochMs;
      }

      public void setTimestampEpochMs(long timestampEpochMs) {
        this.timestampEpochMs = timestampEpochMs;
      }
    }

    @Schema(description = "Payload used when Type is REF_ASSIGNMENTS.")
    public static class RefAssignments {
      @Schema(description = "ID or Name of the Head Referee.", example = "John Smith")
      private String headReferee;

      @Schema(description = "List of IDs or Names of assisting officials.")
      private List<String> assistants;

      @Schema(description = "ID or Name of the designated scorekeeper.", example = "Jane Doe")
      private String scorekeeper;

      public RefAssignments() {
      }

      public String getHeadReferee() {
        return headReferee;
      }

      public void setHeadReferee(String headReferee) {
        this.headReferee = headReferee;
      }

      public List<String> getAssistants() {
        return assistants;
      }

      public void setAssistants(List<String> assistants) {
        this.assistants = assistants;
      }

      public String getScorekeeper() {
        return scorekeeper;
      }

      public void setScorekeeper(String scorekeeper) {
        this.scorekeeper = scorekeeper;
      }
    }

    @Schema(description = "Payload used when Type is TEAM_ASSIGNMENTS.")
    public static class TeamAssignments {
      @Schema(description = "Unique ID for the home team.", example = "team_101")
      private String homeTeamId;

      @Schema(description = "Display name for the home team.", example = "Lakers")
      private String homeTeamName;

      @Schema(description = "Unique ID for the away team.", example = "team_202")
      private String awayTeamId;

      @Schema(description = "Display name for the away team.", example = "Celtics")
      private String awayTeamName;

      public TeamAssignments() {
      }

      public String getHomeTeamId() {
        return homeTeamId;
      }

      public void setHomeTeamId(String homeTeamId) {
        this.homeTeamId = homeTeamId;
      }

      public String getHomeTeamName() {
        return homeTeamName;
      }

      public void setHomeTeamName(String homeTeamName) {
        this.homeTeamName = homeTeamName;
      }

      public String getAwayTeamId() {
        return awayTeamId;
      }

      public void setAwayTeamId(String awayTeamId) {
        this.awayTeamId = awayTeamId;
      }

      public String getAwayTeamName() {
        return awayTeamName;
      }

      public void setAwayTeamName(String awayTeamName) {
        this.awayTeamName = awayTeamName;
      }
    }
  }
}
