package bigleagues.betting;

import bigleagues.admin.keys.KeyService;
import bigleagues.auth.AccessToken;
import bigleagues.betting.BettingDTOs.*;
import bigleagues.games.Game;
import bigleagues.games.GameRepository;
import bigleagues.leagues.LeagueMemberRepository;
import bigleagues.users.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.NoSuchElementException;

/**
 * REST controller for the BigBucks betting system.
 *
 * @author Dylan Kramer
 */
@RestController
@RequestMapping("/betting")
@Tag(name = "Betting", description = "BigBucks betting — wallets, game lines, and wagers")
@SecurityRequirement(name = "bearerAuth")
public class BettingController {

  private static final Logger log = LoggerFactory.getLogger(BettingController.class);

  private final BettingService bettingService;
  private final UserRepository userRepo;
  private final KeyService keyService;
  private final GameRepository gameRepository;
  private final LeagueMemberRepository leagueMemberRepository;

  public BettingController(BettingService bettingService, UserRepository userRepo,
      KeyService keyService, GameRepository gameRepository,
      LeagueMemberRepository leagueMemberRepository) {
    this.bettingService = bettingService;
    this.userRepo = userRepo;
    this.keyService = keyService;
    this.gameRepository = gameRepository;
    this.leagueMemberRepository = leagueMemberRepository;
  }

  @Operation(summary = "Get your BigBucks wallet", description = "Requires Global BET permission. Returns balance for the authenticated user.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Wallet returned"),
      @ApiResponse(responseCode = "401", description = "Missing or invalid token"),
      @ApiResponse(responseCode = "403", description = "User lacks BET permission")
  })
  @GetMapping("/wallet")
  public ResponseEntity<?> getWallet(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader) {
    try {
      User user = AccessToken.getUser(userRepo, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      if (!Permissions.check_or(user.getPermissions(), Permissions.requires(Permissions.Role.BET))) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You do not have betting privileges");
      }

      return ResponseEntity.ok(bettingService.getWallet(user.getId()));
    } catch (Exception e) {
      return ResponseEntity.badRequest().body("Failed to get wallet");
    }
  }

  @Operation(summary = "Buy BigBucks", description = "Requires Global BET permission. Adds mock currency to the user's wallet.")
  @PostMapping("/wallet/topup")
  public ResponseEntity<?> topUp(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @RequestBody TopUpRequest req) {
    try {
      User user = AccessToken.getUser(userRepo, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      if (!Permissions.check_or(user.getPermissions(), Permissions.requires(Permissions.Role.BET))) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Betting account not active");
      }

      return ResponseEntity.ok(bettingService.topUp(user.getId(), req.amount()));
    } catch (IllegalArgumentException e) {
      return ResponseEntity.badRequest().body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.badRequest().body("Top-up failed");
    }
  }

  @Operation(summary = "Get betting line for a game", description = "Requires Global BET permission. View spread and money lines.")
  @GetMapping("/lines/{gameId}")
  public ResponseEntity<?> getLine(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long gameId,
      @RequestParam(required = false) Long playerId,
      @RequestParam(required = false) String statName) {
    try {
      User user = AccessToken.getUser(userRepo, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      if (!Permissions.check_or(user.getPermissions(), Permissions.requires(Permissions.Role.BET))) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Permission denied");
      }

      return ResponseEntity.ok(bettingService.getOrGenerateLine(gameId, playerId, statName));
    } catch (NoSuchElementException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.badRequest().body("Failed to fetch lines");
    }
  }

  @Operation(summary = "Place a bet", description = "Requires Global BET permission. Stake is deducted from wallet immediately.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Bet successful"),
      @ApiResponse(responseCode = "409", description = "Insufficient balance or duplicate wager")
  })
  @PostMapping("/bets")
  public ResponseEntity<?> placeBet(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @RequestBody PlaceBetRequest req) {
    try {
      User user = AccessToken.getUser(userRepo, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      if (!Permissions.check_or(user.getPermissions(), Permissions.requires(Permissions.Role.BET))) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Betting account restricted");
      }

      BetDTO bet = bettingService.placeBet(user.getId(), req);
      return ResponseEntity.ok(bet);
    } catch (IllegalStateException e) {
      return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.badRequest().body(e.getMessage());
    }
  }

  @Operation(summary = "Get my bets", description = "Returns a history of all wagers placed by the authenticated user.")
  @GetMapping("/bets/me")
  public ResponseEntity<?> getMyBets(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader) {
    try {
      User user = AccessToken.getUser(userRepo, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      return ResponseEntity.ok(bettingService.getMyBets(user.getId()));
    } catch (Exception e) {
      return ResponseEntity.badRequest().body("Error fetching bet history");
    }
  }

  @Operation(summary = "Get required stats for settlement", description = "Requires Global VIEW_REQUIRED_STATS or Global SETTLE_BET permission.")
  @GetMapping("/bets/game/{gameId}/required-stats")
  public ResponseEntity<?> getRequiredStats(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long gameId) {
    try {
      User user = AccessToken.getUser(userRepo, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      if (!Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.VIEW_REQUIRED_STATS, Permissions.Role.SETTLE_BET))) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Permission denied");
      }

      return ResponseEntity.ok(bettingService.getRequiredStats(gameId));
    } catch (NoSuchElementException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.badRequest().body("Error fetching required stats");
    }
  }

  @Operation(summary = "Settle bets for a game", description = "Requires Global SETTLE_BET or League-level MODIFY_LEAGUE permission for the host league.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Bets settled successfully"),
      @ApiResponse(responseCode = "403", description = "Lacks permission to settle bets for this league")
  })
  @PostMapping("/settle/{gameId}")
  public ResponseEntity<?> settleBets(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long gameId) {
    try {
      User user = AccessToken.getUser(userRepo, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      Game game = gameRepository.findByGameID(gameId);
      if (game == null)
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Game not found");

      boolean hasGlobalPerm = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.SETTLE_BET));
      boolean hasLeaguePerm = leagueMemberRepository.findByLeague_IdAndUser_Id(game.getLeagueID(), user.getId())
          .map(m -> Permissions.check_or(m.getPermissions(), Permissions.requires(Permissions.Role.MODIFY_LEAGUE)))
          .orElse(false);

      if (!hasGlobalPerm && !hasLeaguePerm) {
        log.warn("POST /settle/{} – forbidden: User '{}' lacks settlement permission", gameId, user.getUsername());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body("You do not have permission to settle bets for this league");
      }

      String result = bettingService.settleBets(gameId);
      return ResponseEntity.ok(Map.of("message", result));
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Settlement failed: " + e.getMessage());
    }
  }
}
