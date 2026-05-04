package bigleagues.stats;

/**
 * CRUD endpoints for game statistics.
 * Supports any sport via flexible key-value stat entries (statName / statValue).
 * Stats are always tied to a specific game and optionally a user (player).
 *
 * @author Dylan Kramer
 */
import bigleagues.games.Game;
import bigleagues.games.GameRepository;
import bigleagues.admin.keys.KeyService;
import bigleagues.auth.AccessToken;
import bigleagues.users.Permissions;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/stats")
@Tag(name = "stats", description = "Submit and retrieve per-player game statistics")
public class GameStatController {

  private static final Logger log = LoggerFactory.getLogger(GameStatController.class);

  private final GameStatRepository gameStatRepo;
  private final GameRepository gameRepository;
  private final UserRepository userRepository;
  private final KeyService keyService;

  public GameStatController(GameStatRepository gameStatRepo, GameRepository gameRepository,
      UserRepository userRepository, KeyService keyService) {
    this.gameStatRepo = gameStatRepo;
    this.gameRepository = gameRepository;
    this.userRepository = userRepository;
    this.keyService = keyService;
  }

  @Operation(summary = "Add stat entries", description = "Requires Global CREATE_STAT permission. Creates one or more stat records. Each entry requires gameID, statName, and statValue. If userID is provided it is a player stat; if null it is a game-level stat.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Stats created successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "[{\"statID\": 1, \"gameID\": 2, \"userID\": null, \"statName\": \"team1Score\", \"statValue\": 78.0}]"))),
      @ApiResponse(responseCode = "401", description = "Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "403", description = "Lacks permission to create stats"),
      @ApiResponse(responseCode = "400", description = "Missing required fields in one or more entries")
  })
  @Transactional
  @PostMapping
  public ResponseEntity<?> createStats(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @RequestBody List<GameStatDTO> body) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      if (!Permissions.check_or(user.getPermissions(), Permissions.requires(Permissions.Role.CREATE_STAT))) {
        log.warn("POST /stats - forbidden: User {} lacks CREATE_STAT permission", user.getId());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You do not have permission to submit stats");
      }

      if (body == null || body.isEmpty()) {
        throw new IllegalArgumentException("Request body must contain at least one stat entry");
      }

      // Validation check
      for (GameStatDTO dto : body) {
        if (dto.gameID() == null)
          throw new IllegalArgumentException("gameID is required");
        if (dto.statName() == null || dto.statName().isBlank())
          throw new IllegalArgumentException("statName is required");
        if (dto.statValue() == null)
          throw new IllegalArgumentException("statValue is required");
      }

      // Add stats to repo
      List<GameStatDTO> response = new ArrayList<>();
      for (GameStatDTO dto : body) {
        Game game = gameRepository.findByGameID(dto.gameID());
        if (game == null) {
          throw new IllegalArgumentException("Game with ID " + dto.gameID() + " does not exist");
        }

        User targetUser = null;
        if (dto.userID() != null) {
          targetUser = userRepository.findById(dto.userID())
              .orElseThrow(() -> new IllegalArgumentException("User with ID " + dto.userID() + " does not exist"));
        }

        GameStat stat = new GameStat(game, targetUser, dto.statName(), dto.statValue());
        GameStat saved = gameStatRepo.save(stat);

        response.add(new GameStatDTO(
            saved.getStatID(),
            saved.getGame().getGameID(),
            saved.getUser() != null ? saved.getUser().getId() : null,
            saved.getStatName(),
            saved.getStatValue()));
      }
      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Unexpected error");
    }
  }

  @Operation(summary = "Get all stats for a game", description = "Requires Global VIEW_STAT permission. Returns all stat entries (game-level and player) for the given game.")
  @GetMapping("/game/{gameID}")
  public ResponseEntity<?> getStatsByGame(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long gameID) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      if (!Permissions.check_or(user.getPermissions(), Permissions.requires(Permissions.Role.VIEW_STAT))) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You do not have permission to view game stats");
      }

      List<GameStat> stats = gameStatRepo.findAllByGame_GameID(gameID);
      List<GameStatDTO> response = new ArrayList<>();
      for (GameStat s : stats) {
        response.add(new GameStatDTO(s.getStatID(), s.getGame().getGameID(),
            s.getUser() != null ? s.getUser().getId() : null, s.getStatName(), s.getStatValue()));
      }
      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to retrieve game stats");
    }
  }

  @Operation(summary = "Get all stats for a user", description = "Requires Global VIEW_STAT permission, OR the authenticated user must be requesting their own stats.")
  @GetMapping("/user/{userID}")
  public ResponseEntity<?> getStatsByUser(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long userID) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      boolean hasGlobalPerm = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.VIEW_STAT));
      boolean isSelf = user.getId().equals(userID);

      if (!hasGlobalPerm && !isSelf) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body("You do not have permission to view another player's stats");
      }

      List<GameStat> stats = gameStatRepo.findAllByUser_Id(userID);
      List<GameStatDTO> response = new ArrayList<>();
      for (GameStat s : stats) {
        response.add(new GameStatDTO(s.getStatID(), s.getGame().getGameID(), s.getUser().getId(), s.getStatName(),
            s.getStatValue()));
      }
      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to retrieve user stats");
    }
  }

  @Operation(summary = "Update a stat", description = "Requires Global MODIFY_STAT permission. Updates an existing stat entry.")
  @PutMapping("/{statID}")
  public ResponseEntity<?> updateStat(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @RequestBody GameStatDTO body,
      @PathVariable Long statID) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      if (!Permissions.check_or(user.getPermissions(), Permissions.requires(Permissions.Role.MODIFY_STAT))) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You do not have permission to modify stats");
      }

      GameStat stat = gameStatRepo.findByStatID(statID);
      if (stat == null)
        throw new IllegalArgumentException("No stat found with ID " + statID);

      if (body.statName() != null && !body.statName().isBlank()) {
        stat.setStatName(body.statName());
      }
      if (body.statValue() != null) {
        stat.setStatValue(body.statValue());
      }

      GameStat saved = gameStatRepo.save(stat);
      return ResponseEntity.ok(new GameStatDTO(
          saved.getStatID(),
          saved.getGame().getGameID(),
          saved.getUser() != null ? saved.getUser().getId() : null,
          saved.getStatName(),
          saved.getStatValue()));

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Unexpected error updating stat");
    }
  }

  @Operation(summary = "Delete a single stat entry", description = "Requires Global DELETE_STAT permission. Deletes the stat with the given ID.")
  @DeleteMapping("/{statID}")
  public ResponseEntity<?> deleteStat(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long statID) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      if (!Permissions.check_or(user.getPermissions(), Permissions.requires(Permissions.Role.DELETE_STAT))) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You do not have permission to delete stats");
      }

      GameStat stat = gameStatRepo.findByStatID(statID);
      if (stat == null)
        throw new IllegalArgumentException("No stat with that ID");

      gameStatRepo.delete(stat);
      return ResponseEntity.ok(Map.of("message", "Deleted successfully"));

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Unexpected error deleting stat");
    }
  }
}
