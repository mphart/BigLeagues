package bigleagues.games;

import bigleagues.auth.AccessToken;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.transaction.Transactional;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * GameController for CRUD operations for Games
 * All endpoints use bearer token auth, because if you aren't a user, you
 * shouldn't access games
 *
 * @author Dylan Kramer
 * @author Brady Bangasser
 */
@RestController
@Tag(name = "Games", description = "CRUD operations for games")
public class GameController {

  private final GameRepository gameRepository;
  private final UserRepository userRepository;

  public GameController(GameRepository gameRepository, UserRepository userRepository) {
    this.gameRepository = gameRepository;
    this.userRepository = userRepository;
  }

  @Operation(summary = "List all games", description = "Returns a list of all games in the system. Requires a valid Bearer token.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Successfully retrieved all games", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "[{\"id\": 1, \"leagueID\": 2, \"team1ID\": 5, \"team2ID\": 22, \"status\": \"SCHEDULED\", \"time\": \"2026-03-10T15:00:00Z\", \"location\": \"Lied Rec\"}]"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or malformed Bearer token"))),
      @ApiResponse(responseCode = "400", description = "Failed to retrieve games due to a bad request", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Failed to list games: <reason>")))
  })
  @GetMapping("/games")
  public ResponseEntity<?> listGames(
      @Parameter(description = "Bearer token for authentication", required = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }
    try {
      String tokenString = authHeader.substring(7).trim();
      AccessToken token = AccessToken.parse(tokenString);
      token.getRequiredContent();
      List<Game> games = gameRepository.findAll();
      List<GameDTO> response = new ArrayList<>();
      for (Game game : games) {
        response.add(new GameDTO(
            game.getGameID(),
            game.getLeagueID(),
            game.getTeam1ID(),
            game.getTeam2ID(),
            game.getWinningTeamID(),
            game.getStatus().name(),
            game.getTime().toString(),
            game.getLocation()));
      }
      return ResponseEntity.ok(response);
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to list games: " + e.getMessage());
    }
  }

  @Operation(summary = "List games by league", description = "Returns all games belonging to the specified league. Requires a valid Bearer token.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Successfully retrieved games for the league", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "[{\"id\": 1, \"leagueID\": 2, \"team1ID\": 5, \"team2ID\": 22, \"status\": \"SCHEDULED\", \"time\": \"2026-03-10T15:00:00Z\", \"location\": \"Lied Rec\"}]"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or malformed Bearer token"))),
      @ApiResponse(responseCode = "404", description = "No games found for the given league ID", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "No games in that league"))),
      @ApiResponse(responseCode = "400", description = "Failed to retrieve games due to a bad request", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Failed to list games: <reason>")))
  })
  @GetMapping("/games/league/{leagueID}")
  public ResponseEntity<?> listGamesByLeagueID(
      @Parameter(description = "Bearer token for authentication", required = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
      @Parameter(description = "ID of the league to retrieve games for", required = true) @PathVariable Long leagueID) {
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }
    try {
      String tokenString = authHeader.substring(7).trim();
      AccessToken token = AccessToken.parse(tokenString);
      token.getRequiredContent();
      List<Game> games = gameRepository.findAllByLeagueID(leagueID);
      if (games.isEmpty()) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No games in that league");
      }
      List<GameDTO> response = new ArrayList<>();
      for (Game game : games) {
        response.add(new GameDTO(
            game.getGameID(),
            game.getLeagueID(),
            game.getTeam1ID(),
            game.getTeam2ID(),
            game.getWinningTeamID(),
            game.getStatus().name(),
            game.getTime().toString(),
            game.getLocation()));
      }
      return ResponseEntity.ok(response);
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to list games: " + e.getMessage());
    }
  }

  @Operation(summary = "Get game by ID", description = "Returns a single game matching the given game ID. Requires a valid Bearer token.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Successfully retrieved the game", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"id\": 1, \"leagueID\": 2, \"team1ID\": 5, \"team2ID\": 22, \"status\": \"SCHEDULED\", \"time\": \"2026-03-10T15:00:00Z\", \"location\": \"Lied Rec\"}"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or malformed Bearer token"))),
      @ApiResponse(responseCode = "404", description = "No game found with the given ID", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "No games with that ID exists"))),
      @ApiResponse(responseCode = "400", description = "Failed to retrieve game due to a bad request", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Failed to list games: <reason>")))
  })
  @GetMapping("/games/{gameID}")
  public ResponseEntity<?> listGamesByGameID(
      @Parameter(description = "Bearer token for authentication", required = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
      @Parameter(description = "ID of the game to retrieve", required = true) @PathVariable Long gameID) {
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }
    try {
      String tokenString = authHeader.substring(7).trim();
      AccessToken token = AccessToken.parse(tokenString);
      token.getRequiredContent();
      Game game = gameRepository.findByGameID(gameID);
      if (game == null) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No games with that ID exists");
      }
      GameDTO response = new GameDTO(
          game.getGameID(),
          game.getLeagueID(),
          game.getTeam1ID(),
          game.getTeam2ID(),
          game.getWinningTeamID(),
          game.getStatus().name(),
          game.getTime().toString(),
          game.getLocation());
      return ResponseEntity.ok(response);
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to list games: " + e.getMessage());
    }
  }

  @Operation(summary = "List upcoming games", description = "Returns all games scheduled after the current time. Requires a valid Bearer token.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Successfully retrieved upcoming games", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "[{\"id\": 3, \"leagueID\": 2, \"team1ID\": 5, \"team2ID\": 22, \"status\": \"SCHEDULED\", \"time\": \"2026-06-01T18:00:00Z\", \"location\": \"Lied Rec\"}]"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or malformed Bearer token"))),
      @ApiResponse(responseCode = "404", description = "No upcoming games found", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "No upcoming games!"))),
      @ApiResponse(responseCode = "400", description = "Failed to retrieve upcoming games due to a bad request", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Failed to list games: <reason>")))
  })
  @GetMapping("/games/upcoming")
  public ResponseEntity<?> listUpcomingGames(
      @Parameter(description = "Bearer token for authentication", required = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }
    try {
      String tokenString = authHeader.substring(7).trim();
      AccessToken token = AccessToken.parse(tokenString);
      token.getRequiredContent();
      List<Game> games = gameRepository.findAllByTimeAfter(Instant.now());
      if (games.isEmpty()) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No upcoming games!");
      }
      List<GameDTO> response = new ArrayList<>();
      for (Game game : games) {
        response.add(new GameDTO(
            game.getGameID(),
            game.getLeagueID(),
            game.getTeam1ID(),
            game.getTeam2ID(),
            game.getWinningTeamID(),
            game.getStatus().name(),
            game.getTime().toString(),
            game.getLocation()));
      }
      return ResponseEntity.ok(response);
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to list games: " + e.getMessage());
    }
  }

  @GetMapping("/me/games/upcoming")
  public ResponseEntity<?> listMyUpcomingGames(
      @Parameter(description = "Bearer token for authentication", required = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader);

      if (user == null) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body("Missing or invalid Bearer token");
      }

      List<Game> games = gameRepository.findAllByTimeAfterUserId(Instant.now(), user.getId());
      if (games.isEmpty()) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No upcoming games!");
      }

      return ResponseEntity.ok(games.stream().map(Game::toDTO));

    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to list games: " + e.getMessage());
    }
  }

  @Operation(summary = "Create a game", description = "Schedules a new game. Requires leagueID, team1ID, team2ID, time (ISO-8601), and location. Requires a valid Bearer token.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Game scheduled successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"game scheduled successfully!\"}"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or malformed Bearer token"))),
      @ApiResponse(responseCode = "400", description = "Invalid request body — missing fields, duplicate team IDs, or null league/team IDs", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Bad request\", \"message\": \"League is invalid, teamIDs are identical, or a teamID is null!\"}")))
  })
  @Transactional
  @PostMapping("/games")
  public ResponseEntity<?> createGame(
      @Parameter(description = "Bearer token for authentication", required = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
      @Parameter(description = "Game details to create", required = true) @RequestBody GameDTO req) {
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }
    if (req == null) {
      return ResponseEntity.badRequest()
          .body(Map.of("error", "Bad request", "message", "Format issues; fill in all fields."));
    }
    if (req.leagueID() == null || Objects.equals(req.team1ID(), req.team2ID()) || req.team1ID() == null
        || req.team2ID() == null) {
      return ResponseEntity.badRequest()
          .body(Map.of("error", "Bad request", "message",
              "League is invalid, teamIDs are identical, or a teamID is null!"));
    }
    try {
      String tokenString = authHeader.substring(7).trim();
      AccessToken token = AccessToken.parse(tokenString);
      token.getRequiredContent();
      Game game = new Game(req.leagueID(), req.team1ID(), req.team2ID(), Instant.parse(req.time()), req.location());
      gameRepository.save(game);
      return ResponseEntity.ok(Map.of("message", "game scheduled successfully!"));
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to create a game: " + e.getMessage());
    }
  }

  @Operation(summary = "Update a game", description = "Updates the status, time, and/or location of an existing game. GameID, leagueID, team1ID, and team2ID cannot be changed. Requires a valid Bearer token.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Game updated successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"id\": 1, \"leagueID\": 2, \"team1ID\": 5, \"team2ID\": 22, \"status\": \"IN_PROGRESS\", \"time\": \"2026-03-10T15:00:00Z\", \"location\": \"Lied Rec\"}"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or malformed Bearer token"))),
      @ApiResponse(responseCode = "404", description = "No game found with the given ID", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "No game with that ID"))),
      @ApiResponse(responseCode = "400", description = "Attempted to update protected fields or invalid status value", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid status. Allowed values: SCHEDULED, IN_PROGRESS, COMPLETED")))
  })
  @PutMapping("/games/{gameID}")
  public ResponseEntity<?> updateGame(
      @Parameter(description = "Bearer token for authentication", required = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
      @Parameter(description = "Updated game fields (status, time, location only)", required = true) @RequestBody GameDTO req,
      @Parameter(description = "ID of the game to update", required = true) @PathVariable Long gameID) {
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }
    try {
      String tokenString = authHeader.substring(7).trim();
      AccessToken token = AccessToken.parse(tokenString);
      token.getRequiredContent();
      Game game = gameRepository.findByGameID(gameID);
      if (game == null) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No game with that ID");
      }
      if (req.id() != null || req.leagueID() != null || req.team1ID() != null || req.team2ID() != null) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body("GameID, LeagueID, team1ID and team2ID CANNOT be updated!");
      }
      if (req.status() != null) {
        try {
          game.setStatus(GameStatus.fromString(req.status()));
        } catch (IllegalArgumentException e) {
          return ResponseEntity.status(HttpStatus.BAD_REQUEST)
              .body("Invalid status. Allowed values: SCHEDULED, IN_PROGRESS, COMPLETED");
        }
      }
      // Sets the winning team to the correct teamID
      if (req.winningTeamID() != null) {
        game.setWinningTeamID(req.winningTeamID());
      }
      if (req.time() != null) {
        game.setTime(Instant.parse(req.time()));
      }
      if (req.location() != null) {
        game.setLocation(req.location());
      }
      gameRepository.save(game);
      GameDTO response = new GameDTO(
          game.getGameID(),
          game.getLeagueID(),
          game.getTeam1ID(),
          game.getTeam2ID(),
          game.getWinningTeamID(),
          game.getStatus().name(),
          game.getTime().toString(),
          game.getLocation());
      return ResponseEntity.ok(response);
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to update the game: " + e.getMessage());
    }
  }

  @Operation(summary = "Delete a game", description = "Deletes the game with the given ID. Requires a valid Bearer token.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Game deleted successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Deleted successfully\"}"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or malformed Bearer token"))),
      @ApiResponse(responseCode = "404", description = "No game found with the given ID", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "No game with that ID"))),
      @ApiResponse(responseCode = "500", description = "Database or server error during deletion", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Failed to delete game due to database error")))
  })
  @DeleteMapping("/games/{gameID}")
  public ResponseEntity<?> deleteGame(
      @Parameter(description = "Bearer token for authentication", required = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
      @Parameter(description = "ID of the game to delete", required = true) @PathVariable Long gameID) {
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }
    try {
      String tokenString = authHeader.substring(7).trim();
      AccessToken token = AccessToken.parse(tokenString);
      token.getRequiredContent();
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    }
    if (!gameRepository.existsById(gameID)) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No game with that ID");
    }
    try {
      gameRepository.deleteById(gameID);
      return ResponseEntity.ok(Map.of("message", "Deleted successfully"));
    } catch (DataAccessException e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body("Failed to delete game due to database error");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to delete game: " + e.getMessage());
    }
  }
}
