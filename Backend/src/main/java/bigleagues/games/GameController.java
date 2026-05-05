package bigleagues.games;

import bigleagues.admin.keys.KeyService;
import bigleagues.auth.AccessToken;
import bigleagues.leagues.LeagueMemberRepository;
import bigleagues.leagues.stream.Stream;
import bigleagues.leagues.stream.StreamRepository;
import bigleagues.users.Permissions;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.transaction.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * GameController for CRUD operations for Games
 * 
 * @author Dylan Kramer
 * @author Brady Bangasser
 */
@RestController
@Tag(name = "Games", description = "CRUD operations for games with contextual permissions")
public class GameController {

  private static final Logger log = LoggerFactory.getLogger(GameController.class);

  private final GameRepository gameRepository;
  private final UserRepository userRepository;
  private final LeagueMemberRepository leagueMemberRepository;
  private final KeyService keyService;
  private final StreamRepository streamRepository;

  public GameController(GameRepository gameRepository, UserRepository userRepository,
      LeagueMemberRepository leagueMemberRepository, KeyService keyService, StreamRepository streamRepository) {
    this.gameRepository = gameRepository;
    this.userRepository = userRepository;
    this.leagueMemberRepository = leagueMemberRepository;
    this.keyService = keyService;
    this.streamRepository = streamRepository;
  }

  @Operation(summary = "List all games", description = "Requires Global VIEW_GAME or LIST_LEAGUES permission.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Successfully retrieved all games"),
      @ApiResponse(responseCode = "401", description = "Invalid token"),
      @ApiResponse(responseCode = "403", description = "Lacks permission to view global game list")
  })
  @GetMapping("/games")
  public ResponseEntity<?> listGames(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      if (!Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.VIEW_GAME, Permissions.Role.LIST_LEAGUES))) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied");
      }

      List<Game> games = gameRepository.findAll();
      return ResponseEntity.ok(games.stream().map(Game::toDTO).toList());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to list games");
    }
  }

  @Operation(summary = "List games by league", description = "Requires Global VIEW_GAME or active membership in the requested league.")
  @GetMapping("/games/league/{leagueID}")
  public ResponseEntity<?> listGamesByLeagueID(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long leagueID) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      boolean hasGlobalPerm = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.VIEW_GAME));
      boolean isMember = leagueMemberRepository.findByLeague_IdAndUser_Id(leagueID, user.getId()).isPresent();

      if (!hasGlobalPerm && !isMember) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied to this league's games");
      }

      List<Game> games = gameRepository.findAllByLeagueID(leagueID);
      if (games.isEmpty())
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No games in that league");

      return ResponseEntity.ok(games.stream().map(Game::toDTO).toList());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Error retrieving league games");
    }
  }

  @Operation(summary = "Get game by ID", description = "Requires Global VIEW_GAME or membership in the league hosting the game.")
  @GetMapping("/games/{gameID}")
  public ResponseEntity<?> listGamesByGameID(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long gameID) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      Game game = gameRepository.findByGameID(gameID);
      if (game == null)
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Game not found");

      boolean hasGlobalPerm = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.VIEW_GAME));
      boolean isMember = leagueMemberRepository.findByLeague_IdAndUser_Id(game.getLeagueID(), user.getId()).isPresent();

      if (!hasGlobalPerm && !isMember) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied");
      }

      return ResponseEntity.ok(game.toDTO());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Error retrieving game");
    }
  }

  @GetMapping("/game/{gameID}/streams")
  public ResponseEntity<?> listStreamsByGameID(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long gameID) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      List<Stream> streams = streamRepository.findByGameGameID(gameID);
      log.error(streams.get(0).getId().toString());

      return ResponseEntity.ok(streams.stream().map(Stream::toDto));
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Error retrieving game");
    }
  }

  @Operation(summary = "Create a game", description = "Requires Global CREATE_GAME or League-level MODIFY_LEAGUE permission.")
  @Transactional
  @PostMapping("/games")
  public ResponseEntity<?> createGame(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @RequestBody GameDTO req) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      if (req.leagueID() == null || Objects.equals(req.team1ID(), req.team2ID()) || req.team1ID() == null
          || req.team2ID() == null) {
        return ResponseEntity.badRequest().body("Invalid game details provided");
      }

      // Permission Check
      boolean hasGlobalPerm = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.CREATE_GAME));
      boolean hasLeaguePerm = leagueMemberRepository.findByLeague_IdAndUser_Id(req.leagueID(), user.getId())
          .map(m -> Permissions.check_or(m.getPermissions(), Permissions.requires(Permissions.Role.MODIFY_LEAGUE)))
          .orElse(false);

      if (!hasGlobalPerm && !hasLeaguePerm) {
        log.warn("POST /games - forbidden: User {} lacks permission for League {}", user.getId(), req.leagueID());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Permission denied to schedule games for this league");
      }

      Game game = new Game(req.leagueID(), req.team1ID(), req.team2ID(), Instant.parse(req.time()), req.location());
      gameRepository.save(game);
      return ResponseEntity.ok(Map.of("message", "game scheduled successfully!"));
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to create game: " + e.getMessage());
    }
  }

  @Operation(summary = "Update a game", description = "Requires Global MODIFY_GAME or League-level MODIFY_LEAGUE permission.")
  @Transactional
  @PutMapping("/games/{gameID}")
  public ResponseEntity<?> updateGame(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @RequestBody GameDTO req,
      @PathVariable Long gameID) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      Game game = gameRepository.findByGameID(gameID);
      if (game == null)
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Game not found");

      // Permission Check
      boolean hasGlobalPerm = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.MODIFY_GAME));
      boolean hasLeaguePerm = leagueMemberRepository.findByLeague_IdAndUser_Id(game.getLeagueID(), user.getId())
          .map(m -> Permissions.check_or(m.getPermissions(), Permissions.requires(Permissions.Role.MODIFY_LEAGUE)))
          .orElse(false);

      if (!hasGlobalPerm && !hasLeaguePerm) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Permission denied to update this game");
      }

      if (req.id() != null || req.leagueID() != null || req.team1ID() != null || req.team2ID() != null) {
        return ResponseEntity.badRequest().body("Protected IDs cannot be updated!");
      }

      if (req.status() != null) {
        game.setStatus(GameStatus.fromString(req.status()));
      }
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
      return ResponseEntity.ok(game.toDTO());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Update failed: " + e.getMessage());
    }
  }

  @Operation(summary = "Delete a game", description = "Requires Global DELETE_GAME or League-level MODIFY_LEAGUE permission.")
  @DeleteMapping("/games/{gameID}")
  public ResponseEntity<?> deleteGame(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long gameID) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      Game game = gameRepository.findByGameID(gameID);
      if (game == null)
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Game not found");

      boolean hasGlobalPerm = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.DELETE_GAME));
      boolean hasLeaguePerm = leagueMemberRepository.findByLeague_IdAndUser_Id(game.getLeagueID(), user.getId())
          .map(m -> Permissions.check_or(m.getPermissions(), Permissions.requires(Permissions.Role.MODIFY_LEAGUE)))
          .orElse(false);

      if (!hasGlobalPerm && !hasLeaguePerm) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Permission denied to delete this game");
      }

      gameRepository.deleteById(gameID);
      return ResponseEntity.ok(Map.of("message", "Deleted successfully"));
    } catch (DataAccessException e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Database error");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error: " + e.getMessage());
    }
  }
}
