package bigleagues.leagues.stream;

import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.security.Key;

import bigleagues.games.Game;
import bigleagues.games.GameRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import com.github.f4b6a3.ulid.Ulid;
import com.github.f4b6a3.ulid.UlidFactory;

import bigleagues.admin.keys.KeyService;
import bigleagues.auth.AccessToken;
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueMember;
import bigleagues.leagues.LeagueMemberRepository;
import bigleagues.leagues.LeagueRepository;
import bigleagues.users.Permissions;
import bigleagues.users.User;
import bigleagues.users.UserRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;

@RestController
@Tag(name = "Streaming", description = "Endpoints for managing league live streams and WebRTC signaling")
public class StreamController {

  private static final Logger log = LoggerFactory.getLogger(StreamController.class);

  private final UserRepository userRepository;
  private final LeagueRepository leagueRepository;
  private final LeagueMemberRepository leagueMemberRepository;
  private final StreamRepository streamRepository;
  private final KeyService keyService;
  private final GameRepository gameRepository;

  @Value("${stream.jwt.secret}")
  private String jwtSecretString;

  private Key jwtSecretKey;

  @PostConstruct
  public void init() {
    jwtSecretKey = Keys.hmacShaKeyFor(java.util.Base64.getDecoder().decode(jwtSecretString));
  }

  public StreamController(UserRepository userRepository, LeagueRepository leagueRepository,
                          LeagueMemberRepository leagueMemberRepository, StreamRepository streamRepository,
                          KeyService keyService, GameRepository gameRepository) {
    this.userRepository = userRepository;
    this.leagueRepository = leagueRepository;
    this.leagueMemberRepository = leagueMemberRepository;
    this.streamRepository = streamRepository;
    this.keyService = keyService;
    this.gameRepository = gameRepository;
  }

  @Operation(summary = "Start a league stream", description = "Creates a new live stream for a league and returns the stream details along with a WebRTC signaling JWT. "
          + "Requires Global CREATE_STREAM permission, OR League-level CREATE_STREAM/MODIFY_LEAGUE permission.")
  @ApiResponses({
          @ApiResponse(responseCode = "200", description = "Stream started successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"stream\": {\"id\": \"01H...\"}, \"signalingToken\": \"eyJhbG...\"}"))),
          @ApiResponse(responseCode = "401", description = "Missing or invalid Bearer token"),
          @ApiResponse(responseCode = "403", description = "Authenticated user lacks permission to start a stream for this league"),
          @ApiResponse(responseCode = "404", description = "League not found"),
          @ApiResponse(responseCode = "500", description = "Unexpected server error")
  })
  @PostMapping("/league/{id}/stream")
  public ResponseEntity<?> postLeagueStream(
          @Parameter(description = "Bearer token – format: 'Bearer <token>'") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
          @Parameter(description = "Unique ID of the league to stream for") @PathVariable("id") Long leagueId, @RequestBody StreamCreateDTO stream) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null) {
        log.warn("POST /league/{}/stream – rejected: invalid or expired token", leagueId);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
      }

      boolean hasGlobalPermission = Permissions.check_or(user.getPermissions(),
              Permissions.requires(Permissions.Role.CREATE_STREAM));

      Optional<LeagueMember> lm = leagueMemberRepository.findByLeague_IdAndUser_Id(leagueId, user.getId());
      boolean hasLeaguePermission = lm
              .map(m -> Permissions.check_or(m.getPermissions(),
                      Permissions.requires(Permissions.Role.CREATE_STREAM, Permissions.Role.MODIFY_LEAGUE)))
              .orElse(false);

      if (!hasGlobalPermission && !hasLeaguePermission) {
        log.warn("POST /league/{}/stream – forbidden: user '{}' (id={}) lacks permission", leagueId, user.getUsername(),
                user.getId());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body("You do not have permission to start a stream for this league");
      }

      League l = leagueRepository.findById(leagueId)
              .orElseThrow(() -> new IllegalArgumentException("League with ID " + leagueId + " does not exist"));

      Optional<Game> g = gameRepository.findById(stream.gameId());

      if (g.isEmpty()) {
        return ResponseEntity.notFound().build();
      }

      Stream s = new Stream(new UlidFactory().create(), l, Stream.GameStatus.IN_PROGRESS, g.get(), user.getId(), 0L, Instant.now(),
              null);
      streamRepository.save(s);

      DataSocket.start_stream(s.getId());

      boolean isBroadcaster = true;
      String signalingToken = generateCustomSignalingJwt(user.getId().toString(), s.getId().toString(), isBroadcaster);

      Map<String, Object> response = new HashMap<>();
      response.put("stream", s.toDto());
      response.put("signalingToken", signalingToken);

      log.info("POST /league/{}/stream – stream started by user '{}' (id={})", leagueId, user.getUsername(),
              user.getId());

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      log.error("POST /league/{}/stream – unexpected error", leagueId, e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
              .body("Unexpected error occurred while starting stream");
    }
  }

  @PostMapping("/league/{id}/stream/{sid}")
  public ResponseEntity<?> postLeagueStreamJoin(
          @Parameter(description = "Bearer token – format: 'Bearer <token>'") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
          @Parameter(description = "Unique ID of the league to stream for") @PathVariable("id") Long leagueId,
          @PathVariable("sid") String streamId) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null) {
        log.warn("POST /league/{}/stream – rejected: invalid or expired token", leagueId);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
      }

      boolean hasGlobalPermission = Permissions.check_or(user.getPermissions(),
              Permissions.requires(Permissions.Role.CREATE_STREAM));

      Optional<LeagueMember> lm = leagueMemberRepository.findByLeague_IdAndUser_Id(leagueId, user.getId());
      boolean hasLeaguePermission = lm
              .map(m -> Permissions.check_or(m.getPermissions(),
                      Permissions.requires(Permissions.Role.VIEW_STREAM, Permissions.Role.MODIFY_LEAGUE)))
              .orElse(false);

      if (!hasGlobalPermission && !hasLeaguePermission) {
        log.warn("POST /league/{}/stream – forbidden: user '{}' (id={}) lacks permission", leagueId, user.getUsername(),
                user.getId());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body("You do not have permission to start a stream for this league");
      }

      League l = leagueRepository.findById(leagueId)
              .orElseThrow(() -> new IllegalArgumentException("League with ID " + leagueId + " does not exist"));

      Optional<Stream> stream = streamRepository.findById(Ulid.from(streamId));

      if (stream.isEmpty()) {
        return ResponseEntity.notFound().build();
      }

      boolean isBroadcaster = false;
      String signalingToken = generateCustomSignalingJwt(user.getId().toString(), stream.get().getId().toString(),
              isBroadcaster);

      Map<String, Object> response = new HashMap<>();
      response.put("stream", stream.get().toDto());
      response.put("signalingToken", signalingToken);

      log.info("POST /league/{}/stream – stream started by user '{}' (id={})", leagueId, user.getUsername(),
              user.getId());

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      log.error("POST /league/{}/stream – unexpected error", leagueId, e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
              .body("Unexpected error occurred while starting stream");
    }
  }

  @DeleteMapping("/league/{id}/stream/{sid}")
  public ResponseEntity<?> deleteLeagueStream(
          @Parameter(description = "Bearer token – format: 'Bearer <token>'") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
          @Parameter(description = "Unique ID of the league to stream for") @PathVariable("id") Long leagueId,
          @PathVariable("sid") String streamId) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null) {
        log.warn("POST /league/{}/stream – rejected: invalid or expired token", leagueId);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
      }

      boolean hasGlobalPermission = Permissions.check_or(user.getPermissions(),
              Permissions.requires(Permissions.Role.DELETE_STREAM));

      Optional<Stream> stream = streamRepository.findById(Ulid.from(streamId));

      if (stream.isEmpty()) {
        return ResponseEntity.notFound().build();
      }

      boolean isOwner = stream.get().getOwner() != null && user.getId().equals(stream.get().getOwner());

      Optional<LeagueMember> lm = leagueMemberRepository.findByLeague_IdAndUser_Id(leagueId, user.getId());
      boolean hasLeaguePermission = isOwner ||
              lm.map(m -> Permissions.check_or(m.getPermissions(),
                      Permissions.requires(Permissions.Role.DELETE_STREAM)))
              .orElse(false);

      if (!hasGlobalPermission && !hasLeaguePermission) {
        log.warn("POST /league/{}/stream – forbidden: user '{}' (id={}) lacks permission", leagueId, user.getUsername(),
                user.getId());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body("You do not have permission to start a stream for this league");
      }

      streamRepository.deleteById(Ulid.from(streamId));

      log.info("POST /league/{}/stream – stream started by user '{}' (id={})", leagueId, user.getUsername(),
              user.getId());

      return ResponseEntity.status(HttpStatus.OK).build();

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      log.error("POST /league/{}/stream – unexpected error", leagueId, e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
              .body("Unexpected error occurred while starting stream");
    }
  }

  private String generateCustomSignalingJwt(String userId, String streamId, boolean isBroadcaster) {
    long expirationTimeMillis = System.currentTimeMillis() + (1000 * 60 * 60 * 4); // 4 Hour Expiration

    return Jwts.builder()
            .setSubject(userId)
            .claim("streamId", streamId)
            .claim("role", isBroadcaster ? "BROADCASTER" : "VIEWER")
            .setIssuedAt(new Date())
            .setExpiration(new Date(expirationTimeMillis))
            .signWith(jwtSecretKey) // Now uses the static secret key loaded via application.properties
            .compact();
  }
}
