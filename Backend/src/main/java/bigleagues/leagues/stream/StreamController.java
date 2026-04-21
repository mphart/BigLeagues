package bigleagues.leagues.stream;

import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.security.Key;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import com.github.f4b6a3.ulid.UlidFactory;

import bigleagues.auth.AccessToken;
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

@RestController
public class StreamController {

  private final UserRepository userRepository;
  private final LeagueRepository leagueRepository;
  private final StreamRepository streamRepository;

  private final Key jwtSecretKey = Keys.secretKeyFor(SignatureAlgorithm.HS256);

  public StreamController(UserRepository userRepository, LeagueRepository leagueRepository,
      StreamRepository streamRepository) {
    this.userRepository = userRepository;
    this.leagueRepository = leagueRepository;
    this.streamRepository = streamRepository;
  }

  @PostMapping("/league/{id}/stream")
  public ResponseEntity<?> postLeagueStream(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable("id") Long leagueId) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken token = AccessToken.parse(tokenString);
      User user = userRepository.findById(token.getRequiredContent().getSub())
          .orElseThrow(() -> new IllegalArgumentException("User not found"));

      League l = leagueRepository.getReferenceById(leagueId);

      Stream s = new Stream(new UlidFactory().create(), l, Stream.GameStatus.IN_PROGRESS, null, 0L, Instant.now(),
          null);
      streamRepository.save(s);

      DataSocket.start_stream(s.getId());

      boolean isBroadcaster = true;
      String signalingToken = generateCustomSignalingJwt(user.getId().toString(), s.getId().toString(), isBroadcaster);

      Map<String, Object> response = new HashMap<>();
      response.put("stream", s.toDto());
      response.put("signalingToken", signalingToken);

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(e.getMessage());
    }
  }

  private String generateCustomSignalingJwt(String userId, String streamId, boolean isBroadcaster) {
    long expirationTimeMillis = System.currentTimeMillis() + (1000 * 60 * 60 * 4);

    return Jwts.builder()
        .setSubject(userId)
        .claim("streamId", streamId)
        .claim("role", isBroadcaster ? "BROADCASTER" : "VIEWER")
        .setIssuedAt(new Date())
        .setExpiration(new Date(expirationTimeMillis))
        .signWith(jwtSecretKey)
        .compact();
  }
}
