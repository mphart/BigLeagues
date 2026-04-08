package bigleagues.stats;
/**
 * CRUD endpoints for game statistics.
 * Supports any sport via flexible key-value stat entries (statName / statValue).
 * Stats are always tied to a specific game and optionally a user (player).
 *
 * @author Dylan Kramer
 */
import bigleagues.Games.Game;
import bigleagues.Games.GameRepository;
import bigleagues.auth.AccessToken;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.transaction.Transactional;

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

  private final GameStatRepository gameStatRepo;
  private final GameRepository gameRepository;
  private final UserRepository userRepository;

  public GameStatController(GameStatRepository gameStatRepo, GameRepository gameRepository, UserRepository userRepository) {
    this.gameStatRepo = gameStatRepo;
    this.gameRepository = gameRepository;
    this.userRepository = userRepository;
  }

  @Operation(summary = "Add stat entries", description = "Creates one or more stat records. Each entry requires gameID, statName, and statValue. If userID is provided it is a player stat; if userID is null it is a game-level stat. Supports game stats, player stats, or a mix of both in one call. Requires a valid Bearer token.")
  @ApiResponses({
          @ApiResponse(responseCode = "200", description = "Stats created successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "[{\"statID\": 1, \"gameID\": 2, \"userID\": null, \"statName\": \"team1Score\", \"statValue\": 78.0}, {\"statID\": 2, \"gameID\": 2, \"userID\": 5, \"statName\": \"points\", \"statValue\": 22.0}]"))),
          @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or malformed Bearer token"))),
          @ApiResponse(responseCode = "400", description = "Missing required fields in one or more entries", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Every entry must have gameID, statName, and statValue")))
  })
  /**
   * Single POST for all stat creation. Accepts a JSON array with one or more entries.
   * Supports game-level stats (no userID) and player stats (with userID) in the same call.
   * EX:
   * [
   *   {"gameID": 2, "statName": "team1Score", "statValue": 78},
   *   {"gameID": 2, "statName": "team2Score", "statValue": 64},
   *   {"gameID": 2, "userID": 5, "statName": "points", "statValue": 22},
   *   {"gameID": 2, "userID": 5, "statName": "assists", "statValue": 7}
   * ]
   */
  @Transactional
  @PostMapping
  ResponseEntity<?> createStats(
          @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
          @RequestBody List<GameStatDTO> body) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken.parse(tokenString);

      if (body == null || body.isEmpty()) {
        throw new IllegalArgumentException("Request body must contain at least one stat entry");
      }

      //validation check; makes sure you actually enter in a stat
      for (GameStatDTO dto : body) {
        if (dto.gameID() == null) {
          throw new IllegalArgumentException("gameID is required");
        }
        if (dto.statName() == null || dto.statName().isBlank()) {
          throw new IllegalArgumentException("statName is required");
        }
        if (dto.statValue() == null) {
          throw new IllegalArgumentException("statValue is required");
        }
      }

      //Adds the game stats to the repo
      List<GameStatDTO> response = new ArrayList<>();
      for (GameStatDTO dto : body) {
        Game game = gameRepository.findByGameID(dto.gameID());
        if (game == null) {
          throw new IllegalArgumentException("Game with ID " + dto.gameID() + " does not exist");
        }

        User user = null;
        if (dto.userID() != null) {
          user = userRepository.findById(dto.userID())
                  .orElseThrow(() -> new IllegalArgumentException("User with ID " + dto.userID() + " does not exist"));
        }

        GameStat stat = new GameStat(game, user, dto.statName(), dto.statValue());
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
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
              .body(e.getClass().getSimpleName() + ": " + e.getMessage());
    }
  }

  @Operation(summary = "Get all stats for a game", description = "Returns all stat entries (game-level and player) for the given game. Requires a valid Bearer token.")
  @ApiResponses({
          @ApiResponse(responseCode = "200", description = "Successfully retrieved stats", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "[{\"statID\": 1, \"gameID\": 2, \"userID\": 5, \"statName\": \"points\", \"statValue\": 22.0}]"))),
          @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or malformed Bearer token")))
  })
  @GetMapping("/game/{gameID}")
  ResponseEntity<?> getStatsByGame(
          @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
          @PathVariable Long gameID) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken.parse(tokenString);

      List<GameStat> stats = gameStatRepo.findAllByGame_GameID(gameID);
      List<GameStatDTO> response = new ArrayList<>();
      for (GameStat s : stats) {
        response.add(new GameStatDTO(s.getStatID(), s.getGame().getGameID(), s.getUser() != null ? s.getUser().getId() : null, s.getStatName(), s.getStatValue()));
      }
      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
              .body(e.getClass().getSimpleName() + ": " + e.getMessage());
    }
  }


  @Operation(summary = "Get all stats for a user across all games", description = "Returns every stat entry for the given user. Requires a valid Bearer token.")
  @ApiResponses({
          @ApiResponse(responseCode = "200", description = "Successfully retrieved stats", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "[{\"statID\": 1, \"gameID\": 2, \"userID\": 5, \"statName\": \"points\", \"statValue\": 22.0}]"))),
          @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or malformed Bearer token")))
  })
  @GetMapping("/user/{userID}")
  ResponseEntity<?> getStatsByUser(
          @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
          @PathVariable Long userID) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken.parse(tokenString);

      List<GameStat> stats = gameStatRepo.findAllByUser_Id(userID);
      List<GameStatDTO> response = new ArrayList<>();
      for (GameStat s : stats) {
        response.add(new GameStatDTO(s.getStatID(), s.getGame().getGameID(), s.getUser().getId(), s.getStatName(), s.getStatValue()));
      }
      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
              .body(e.getClass().getSimpleName() + ": " + e.getMessage());
    }
  }
  @Operation(summary = "Update a single STAT", description = "Update a stat by StatID. Requires a valid Bearer token.")
  @ApiResponses({
          @ApiResponse(responseCode = "200", description = "Successfully updated stat", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "[{\"statID\": 1, \"gameID\": 2, \"userID\": 5, \"statName\": \"points\", \"statValue\": 22.0}]"))),
          @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or malformed Bearer token")))
  })
  @PutMapping("/{statID}")
  ResponseEntity<?> updateStat(
          @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
          @RequestBody GameStatDTO body,
          @PathVariable Long statID) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken.parse(tokenString);

      GameStat stat = gameStatRepo.findByStatID(statID);
      if (stat == null) {
        throw new IllegalArgumentException("No stat with that ID");
      }
      if (body.gameID() != null || body.userID() != null) {
        throw new IllegalArgumentException("gameID and userID CANNOT be updated!");
      }
      if (body.statName() != null && !body.statName().isBlank()) {
        stat.setStatName(body.statName());
      }
      if (body.statValue() != null) {
        stat.setStatValue(body.statValue());
      }

      GameStat saved = gameStatRepo.save(stat);
      GameStatDTO response = new GameStatDTO(saved.getStatID(), saved.getGame().getGameID(), saved.getUser() != null ? saved.getUser().getId() : null, saved.getStatName(), saved.getStatValue());
      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
              .body(e.getClass().getSimpleName() + ": " + e.getMessage());
    }
  }


  @Operation(summary = "Delete a single stat entry", description = "Deletes the stat with the given ID. Requires a valid Bearer token.")
  @ApiResponses({
          @ApiResponse(responseCode = "200", description = "Stat deleted successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Deleted successfully\"}"))),
          @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or malformed Bearer token"))),
          @ApiResponse(responseCode = "400", description = "No stat found with the given ID", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "No stat with that ID")))
  })
  @DeleteMapping("/{statID}")
  ResponseEntity<?> deleteStat(
          @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
          @PathVariable Long statID) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken.parse(tokenString);

      GameStat stat = gameStatRepo.findByStatID(statID);
      if (stat == null) {
        throw new IllegalArgumentException("No stat with that ID");
      }
      gameStatRepo.delete(stat);
      return ResponseEntity.ok(Map.of("message", "Deleted successfully"));

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
              .body(e.getClass().getSimpleName() + ": " + e.getMessage());
    }
  }

}