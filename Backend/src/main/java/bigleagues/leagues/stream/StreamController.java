package bigleagues.leagues.stream;

import java.time.Instant;

import org.hibernate.annotations.NotFound;
import org.springframework.data.crossstore.ChangeSetPersister.NotFoundException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import com.github.f4b6a3.ulid.Ulid;
import com.github.f4b6a3.ulid.UlidFactory;

import bigleagues.Games.Game;
import bigleagues.auth.AccessToken;
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import jakarta.transaction.Transactional;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
public class StreamController {
  private final UserRepository userRepository;
  private final LeagueRepository leagueRepository;
  private final StreamRepository streamRepository;

  public StreamController(UserRepository userRepository, LeagueRepository leagueRepository,
      StreamRepository streamRepository) {
    this.userRepository = userRepository;
    this.leagueRepository = leagueRepository;
    this.streamRepository = streamRepository;
  }

  @PostMapping("/league/{id}/stream")
  public ResponseEntity<?> postLeagueStream(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "The unique ID of the league receiving the rule") @PathVariable("id") Long leagueId) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      /*
       * String tokenString = authHeader.substring(7);
       * AccessToken token = AccessToken.parse(tokenString);
       * 
       * User user = userRepository.findById(token.getRequiredContent().getSub())
       * .orElseThrow(() -> new IllegalArgumentException(
       * "User with ID " + token.getRequiredContent().getSub() + " does not exist"));
       */

      League l = leagueRepository.getReferenceById(leagueId);

      Stream s = new Stream(new UlidFactory().create(), l, Stream.GameStatus.IN_PROGRESS, null, 0l, Instant.now(),
          (Instant) null);

      streamRepository.save(s);
      DataSocket.start_stream(s.getId());

      return ResponseEntity.ok(s.toDto());

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    }
  }
}
