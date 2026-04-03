package bigleagues.Games;

import bigleagues.auth.AccessToken;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.Operation;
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
 */
@RestController
@RequestMapping("/games")
@Tag(name = "Games", description = "CRUD operations for games")
public class GameController {

  private final GameRepository gameRepository;

  public GameController(GameRepository gameRepository) {
    this.gameRepository = gameRepository;
  }


  @Operation(summary = "List all games", description = "Returns a list of all games in the system. Requires a valid Bearer token.")
  @ApiResponses({
          @ApiResponse(responseCode = "200", description = "Successfully retrieved all games"),
          @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token"),
          @ApiResponse(responseCode = "400", description = "Failed to retrieve games due to a bad request")
  })
  @GetMapping
  public ResponseEntity<?> listGames(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
    // Required= false means request can reach method even w/ missing header
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      // Throws 401 if no Bearer token
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }
    // Token parsing and database read; catches auth issues
    try {
      // Grabs raw token string
      String tokenString = authHeader.substring(7).trim();
      // Parses token into AccessToken
      AccessToken token = AccessToken.parse(tokenString);
      // Validates token; throws error if invalid
      token.getRequiredContent();
      // Fetches games from gameRepo
      List<Game> games = gameRepository.findAll();
      // Creates response list
      List<GameDTO> response = new ArrayList<>();
      // Loops through all games in DB
      for (Game game : games) {
        // Converts the games into gameDTOs with the specified fields
        response.add(new GameDTO(
            game.getGameID(),
            game.getLeagueID(),
            game.getTeam1ID(),
            game.getTeam2ID(),
            game.getStatus().name(),
            game.getTime().toString(),
            game.getLocation()));
      }
      // Returns a 200 OK on success
      return ResponseEntity.ok(response);
      // Catches error and throws status codes if anything goes wrong
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to list games: " + e.getMessage());
    }
  }


  @Operation(summary = "List games by leagueID", description = "Returns all games belonging to the specified league. Requires a valid Bearer token.")
  @ApiResponses({
          @ApiResponse(responseCode = "200", description = "Successfully retrieved games for the league"),
          @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token"),
          @ApiResponse(responseCode = "404", description = "No games found for the given league ID"),
          @ApiResponse(responseCode = "400", description = "Failed to retrieve games due to a bad request")
  })
  // GET /games/{leagueID}
  // Allows you to search games in a specified league ONLY
  // Send gameID as well
  @GetMapping("/league/{leagueID}")
  public ResponseEntity<?> listGamesByLeagueID(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
      @PathVariable Long leagueID) {
    // Required= false means request can reach method even w/ missing header
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      // Throws 401 if no Bearer token
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }
    // Token parsing and database read; catches auth issues
    try {
      // Grabs raw token string
      String tokenString = authHeader.substring(7).trim();
      // Parses token into AccessToken
      AccessToken token = AccessToken.parse(tokenString);
      // Validates token; throws error if invalid
      token.getRequiredContent();
      // Fetches games by LeagueID
      List<Game> games = gameRepository.findAllByLeagueID(leagueID);
      // Returns 404 if no games exist for this league
      if (games.isEmpty()) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No games in that league");
      }

      // Converts games into gameDTOs with the specified fields
      List<GameDTO> response = new ArrayList<>();
      for (Game game : games) {
        response.add(new GameDTO(
            game.getGameID(),
            game.getLeagueID(),
            game.getTeam1ID(),
            game.getTeam2ID(),
            game.getStatus().name(),
            game.getTime().toString(),
            game.getLocation()));
      }

      // Returns a 200 OK on success
      return ResponseEntity.ok(response);
      // Catches error and throws status codes if anything goes wrong
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to list games: " + e.getMessage());
    }
  }


  @Operation(summary = "Get game by gameID", description = "Returns a single game matching the given game ID. Requires a valid Bearer token.")
  @ApiResponses({
          @ApiResponse(responseCode = "200", description = "Successfully retrieved the game"),
          @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token"),
          @ApiResponse(responseCode = "404", description = "No game found with the given ID"),
          @ApiResponse(responseCode = "400", description = "Failed to retrieve game due to a bad request")
  })
  // Allows you to search games by GameID
  @GetMapping("/{gameID}")
  public ResponseEntity<?> listGamesByGameID(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
      @PathVariable Long gameID) {
    // Required= false means request can reach method even w/ missing header
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      // Throws 401 if no Bearer token
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }
    // Token parsing and database read; catches auth issues
    try {
      // Grabs raw token string
      String tokenString = authHeader.substring(7).trim();
      // Parses token into AccessToken
      AccessToken token = AccessToken.parse(tokenString);
      // Validates token; throws error if invalid
      token.getRequiredContent();
      // Fetches games by LeagueID
      Game game = gameRepository.findByGameID(gameID);
      // Returns 404 if no games exist for this league
      if (game == null) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No games with that ID exists");
      }

      // Converts games into gameDTOs with the specified fields
      GameDTO response = new GameDTO(game.getGameID(), game.getLeagueID(), game.getTeam1ID(), game.getTeam2ID(),
          game.getStatus().name(), game.getTime().toString(), game.getLocation());

      // Returns a 200 OK on success
      return ResponseEntity.ok(response);
      // Catches error and throws status codes if anything goes wrong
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
          @ApiResponse(responseCode = "200", description = "Successfully retrieved upcoming games"),
          @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token"),
          @ApiResponse(responseCode = "404", description = "No upcoming games found"),
          @ApiResponse(responseCode = "400", description = "Failed to retrieve upcoming games due to a bad request")
  })
  // Allows you to search by upcoming games
  @GetMapping("/upcoming")
  public ResponseEntity<?> listUpcomingGames(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
    // Required= false means request can reach method even w/ missing header
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      // Throws 401 if no Bearer token
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }
    // Token parsing and database read; catches auth issues
    try {
      // Grabs raw token string
      String tokenString = authHeader.substring(7).trim();
      // Parses token into AccessToken
      AccessToken token = AccessToken.parse(tokenString);
      // Validates token; throws error if invalid
      token.getRequiredContent();
      // Grabs all games after the current time using Instant
      List<Game> games = gameRepository.findAllByTimeAfter(Instant.now());
      // Returns 404 if no games exist for this time period
      if (games.isEmpty()) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No upcoming games!");
      }

      // Converts games into gameDTOs with the specified fields
      List<GameDTO> response = new ArrayList<>();
      for (Game game : games) {
        response.add(new GameDTO(
            game.getGameID(),
            game.getLeagueID(),
            game.getTeam1ID(),
            game.getTeam2ID(),
            game.getStatus().name(),
            game.getTime().toString(),
            game.getLocation()));
      }

      // Returns a 200 OK on success
      return ResponseEntity.ok(response);
      // Catches error and throws status codes if anything goes wrong
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to list games: " + e.getMessage());
    }
  }

  // POST /games
  // Format:
  /*
   * {
   * "leagueID": 0,
   * "team1ID": 5,
   * "team2ID": 22,
   * "time": "2026-03-10 15:00",
   * "location": "Lied Rec"
   * }
   */
  @Operation(summary = "Create a game", description = "Schedules a new game. Requires leagueID, team1ID, team2ID, time (ISO-8601), and location. Requires a valid Bearer token.")
  @ApiResponses({
          @ApiResponse(responseCode = "200", description = "Game scheduled successfully"),
          @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token"),
          @ApiResponse(responseCode = "400", description = "Invalid request body — missing fields, duplicate team IDs, or null league/team IDs")
  })
  @Transactional
  @PostMapping
  public ResponseEntity<?> createGame(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader, @RequestBody GameDTO req) {
    // Required= false means request can reach method even w/ missing header
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      // Throws 401 if no Bearer token
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }
    // Check for null request
    if (req == null) {
      return ResponseEntity.badRequest()
          .body(Map.of("error", "Bad request", "message", "Format issues; fill in all fields."));
    }
    // ONCE TEAMS/LEAGUES are made we need to validate team1ID and team2ID
    // Will eventually be teamRepository.existsByID(team1ID) and then
    // leagueRepo.existsByID(leagueID)
    // For now this makes sure there is a leagueID and team1 and 2 aren't the same
    // team
    if (req.leagueID() == null || Objects.equals(req.team1ID(), req.team2ID()) || req.team1ID() == null
        || req.team2ID() == null) {
      return ResponseEntity.badRequest()
          .body(Map.of("error", "Bad request", "message",
              "League is invalid, teamIDs are identical, or a teamID is null!"));
    }
    // Token parsing and game creation
    try {
      // Grabs raw token string
      String tokenString = authHeader.substring(7).trim();
      // Parses token into AccessToken
      AccessToken token = AccessToken.parse(tokenString);
      // Validates token; throws error if invalid
      token.getRequiredContent();

      // Create a game (Auto set to "Scheduled")
      Game game = new Game(req.leagueID(), req.team1ID(), req.team2ID(), Instant.parse(req.time()), req.location());
      // Save the game in the game repo
      gameRepository.save(game);
      // 200 OK
      return ResponseEntity.ok(Map.of("message", "game scheduled successfully!"));
    }
    // Catches error and throws status codes if anything goes wrong
    catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to create a game: " + e.getMessage());
    }
  }

  @Operation(summary = "Update a game", description = "Updates the status, time, and/or location of an existing game. GameID, leagueID, team1ID, and team2ID cannot be changed. Requires a valid Bearer token.")
  @ApiResponses({
          @ApiResponse(responseCode = "200", description = "Game updated successfully"),
          @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token"),
          @ApiResponse(responseCode = "404", description = "No game found with the given ID"),
          @ApiResponse(responseCode = "400", description = "Attempted to update protected fields or invalid status value")
  })
  // PUT /games/{gameID}
  // Status, Time, Location
  @PutMapping("/{gameID}")
  public ResponseEntity<?> updateGame(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
      @RequestBody GameDTO req, @PathVariable Long gameID) {
    // Required= false means request can reach method even w/ missing header
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      // Throws 401 if no Bearer token
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }
    // Token parsing and game creation
    try {
      // Grabs raw token string
      String tokenString = authHeader.substring(7).trim();
      // Parses token into AccessToken
      AccessToken token = AccessToken.parse(tokenString);
      // Validates token; throws error if invalid
      token.getRequiredContent();
      // Find the referenced game
      Game game = gameRepository.findByGameID(gameID);
      // If game doesn't exist, throw
      if (game == null) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No game with that ID");
      }
      // Throws errors if someone tries updating protected fields
      if (req.id() != null || req.leagueID() != null || req.team1ID() != null || req.team2ID() != null) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body("GameID, LeagueID, team1ID and team2ID CANNOT be updated!");
      }
      // Update status if not null
      if (req.status() != null) {
        // Makes sure that ill-formed requests (EX: "complete" instead of "completed"
        // throw an error and get handled
        try {
          game.setStatus(GameStatus.fromString(req.status()));
        } catch (IllegalArgumentException e) {
          return ResponseEntity.status(HttpStatus.BAD_REQUEST)
              .body("Invalid status. Allowed values: SCHEDULED, IN_PROGRESS, COMPLETED");
        }
      }
      // Update time
      if (req.time() != null) {
        game.setTime(Instant.parse(req.time()));
      }
      // Update location
      if (req.location() != null) {
        game.setLocation(req.location());
      }
      // Save the changes
      gameRepository.save(game);
      // Create a gameDTO object to return
      GameDTO response = new GameDTO(game.getGameID(), game.getLeagueID(), game.getTeam1ID(), game.getTeam2ID(),
          game.getStatus().name(), game.getTime().toString(), game.getLocation());
      // Returns 200 OK on success
      return ResponseEntity.ok(response);
    }
    // Catches error and throws status codes if anything goes wrong
    catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to update the game: " + e.getMessage());
    }
  }

  @Operation(summary = "Delete a game", description = "Deletes the game with the given ID. Requires a valid Bearer token.")
  @ApiResponses({
          @ApiResponse(responseCode = "200", description = "Game deleted successfully"),
          @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token"),
          @ApiResponse(responseCode = "404", description = "No game found with the given ID"),
          @ApiResponse(responseCode = "500", description = "Database or server error during deletion")
  })
  // DELETE /games/{gameID}
  // Delete by gameID?
  @DeleteMapping("/{gameID}")
  public ResponseEntity<?> deleteGame(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
      @PathVariable Long gameID) {
    // Required= false means request can reach method even w/ missing header
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      // Throws 401 if no Bearer token
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }
    // token parsing/auth stuff
    try {
      // Grabs raw token string
      String tokenString = authHeader.substring(7).trim();
      // Parses token into AccessToken
      AccessToken token = AccessToken.parse(tokenString);
      // Validates token; throws error if invalid
      token.getRequiredContent();
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    }
    // If Game doesn't exist, throw an error
    if (!gameRepository.existsById(gameID)) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No game with that ID");
    }

    try {
      // Try to delete the game
      gameRepository.deleteById(gameID);
      // Return 200 OK on success
      return ResponseEntity.ok(Map.of("message", "Deleted successfully"));
      // Errors in case anything goes wrong
    } catch (DataAccessException e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body("Failed to delete game due to database error");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to delete game: " + e.getMessage());
    }
  }
}
