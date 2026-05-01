package bigleagues.betting;

import bigleagues.auth.AccessToken;
import bigleagues.betting.BettingDTOs.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * REST controller for the BigBucks betting system.
 *
 * All endpoints require a valid Bearer token. The user id is extracted from the
 * token so the client never sends it explicitly.
 *
 * @author Dylan Kramer
 */
@RestController
@RequestMapping("/betting")
@Tag(name = "Betting", description = "BigBucks betting — wallets, game lines, and wagers")
public class BettingController {

    private final BettingService bettingService;

    public BettingController(BettingService bettingService) {
        this.bettingService = bettingService;
    }

    //WALLET!
    @Operation(summary = "Get your BigBucks wallet",
            description = "Returns your current balance. Wallet is created with 1000 BigBucks on first access.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Wallet returned",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = "{\"userId\":1,\"username\":\"alice\",\"balance\":1000.00}"))),
            @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token",
                    content = @Content(mediaType = "text/plain",
                            examples = @ExampleObject(value = "Missing or invalid Bearer token")))
    })
    @GetMapping("/wallet")
    public ResponseEntity<?> getWallet(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Long userId = resolveUserId(authHeader);
        if (userId == null) return unauthorized(authHeader);
        try {
            return ResponseEntity.ok(bettingService.getWallet(userId));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Failed to get wallet: " + e.getMessage());
        }
    }

    @Operation(summary = "Buy BigBucks (fake checkout)",
            description = "Adds the requested amount to your wallet. Any positive value is accepted — this is the mock purchase endpoint.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "BigBucks added, updated wallet returned"),
            @ApiResponse(responseCode = "400", description = "Amount must be greater than zero"),
            @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token")
    })
    @PostMapping("/wallet/topup")
    public ResponseEntity<?> topUp(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @RequestBody TopUpRequest req) {
        Long userId = resolveUserId(authHeader);
        if (userId == null) return unauthorized(authHeader);
        try {
            return ResponseEntity.ok(bettingService.topUp(userId, req.amount()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Failed to top up: " + e.getMessage());
        }
    }

    //game betting lines
    @Operation(summary = "Get betting line for a game",
            description = "Returns the spread and money lines for a game. " +
                    "Lines are generated once on first access and never change. " +
                    "Optionally pass ?playerId=X&statName=points to also get/generate a player stat line.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Line returned"),
            @ApiResponse(responseCode = "404", description = "Game not found"),
            @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token")
    })
    @GetMapping("/lines/{gameId}")
    public ResponseEntity<?> getLine(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @PathVariable Long gameId,
            @Parameter(description = "Player user id to generate a stat line for (optional)")
            @RequestParam(required = false) Long playerId,
            @Parameter(description = "Stat name to generate a line for, e.g. 'points' (optional)")
            @RequestParam(required = false) String statName) {
        Long userId = resolveUserId(authHeader);
        if (userId == null) return unauthorized(authHeader);
        try {
            return ResponseEntity.ok(bettingService.getOrGenerateLine(gameId, playerId, statName));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Failed to get line: " + e.getMessage());
        }
    }

    //BETS!
    @Operation(summary = "Place a bet",
            description = "Places a TEAM_WIN or PLAYER_STAT bet. Stake is deducted immediately.\n\n" +
                    "TEAM_WIN body:      { gameId, betType: 'TEAM_WIN', amount, targetTeamId }\n" +
                    "PLAYER_STAT body:   { gameId, betType: 'PLAYER_STAT', amount, " +
                    "targetPlayerId, statName, statDirection: 'OVER'|'UNDER' }")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Bet placed, bet details returned"),
            @ApiResponse(responseCode = "400", description = "Validation error — see message"),
            @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token"),
            @ApiResponse(responseCode = "409", description = "Insufficient balance or duplicate bet")
    })
    @PostMapping("/bets")
    public ResponseEntity<?> placeBet(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @RequestBody PlaceBetRequest req) {
        Long userId = resolveUserId(authHeader);
        if (userId == null) return unauthorized(authHeader);
        try {
            BetDTO bet = bettingService.placeBet(userId, req);
            return ResponseEntity.ok(bet);
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Failed to place bet: " + e.getMessage());
        }
    }

    @Operation(summary = "Get all your bets",
            description = "Returns every bet you have placed across all games, newest first. " +
                    "Includes full details: type, amount, status, payout, and bet-specific fields.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of bets returned (may be empty)"),
            @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token")
    })
    @GetMapping("/bets/me")
    public ResponseEntity<?> getMyBets(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Long userId = resolveUserId(authHeader);
        if (userId == null) return unauthorized(authHeader);
        try {
            List<BetDTO> bets = bettingService.getMyBets(userId);
            return ResponseEntity.ok(bets);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Failed to get bets: " + e.getMessage());
        }
    }

    @Operation(summary = "Get mandatory stats for a game (spec #4)",
            description = "Returns the list of player stats that MUST be recorded in game_stats " +
                    "before all PLAYER_STAT bets on this game can be settled. " +
                    "Each entry shows the player, stat name, the line, how many bets are waiting, " +
                    "and whether the stat has already been entered. " +
                    "Use this to tell the ref/admin what to record.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Required stats list returned (empty = all stats already entered or no PLAYER_STAT bets)"),
            @ApiResponse(responseCode = "404", description = "Game not found"),
            @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token")
    })
    @GetMapping("/bets/game/{gameId}/required-stats")
    public ResponseEntity<?> getRequiredStats(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @PathVariable Long gameId) {
        Long userId = resolveUserId(authHeader);
        if (userId == null) return unauthorized(authHeader);
        try {
            return ResponseEntity.ok(bettingService.getRequiredStats(gameId));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Failed to get required stats: " + e.getMessage());
        }
    }

    //SETTLEMENT ENDPOINTS!
    @Operation(summary = "Settle all bets for a completed game",
            description = "Resolves every PENDING bet on the game. The game must already be COMPLETED " +
                    "with a winningTeamID set (via PUT /games/{id}). " +
                    "All PLAYER_STAT bets whose stats are recorded in game_stats are settled; " +
                    "bets for stats not yet entered remain PENDING and can be settled later. " +
                    "Safe to call multiple times — already-settled bets are skipped.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Settlement summary returned",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = "{\"message\":\"Settled 4 bet(s) for game 1\"}"))),
            @ApiResponse(responseCode = "400", description = "Game is not COMPLETED or has no winningTeamID"),
            @ApiResponse(responseCode = "404", description = "Game not found"),
            @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token")
    })
    @PostMapping("/settle/{gameId}")
    public ResponseEntity<?> settleBets(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @PathVariable Long gameId) {
        Long userId = resolveUserId(authHeader);
        if (userId == null) return unauthorized(authHeader);
        try {
            String result = bettingService.settleBets(gameId);
            return ResponseEntity.ok(Map.of("message", result));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Failed to settle bets: " + e.getMessage());
        }
    }


    //AUTH HELPERS!
    //Parses bearer token to pull userID
    private Long resolveUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return null;
        try {
            AccessToken token = AccessToken.parse(authHeader.substring(7).trim());
            return token.getRequiredContent().getSub();
        } catch (Exception e) {
            return null;
        }
    }
    //Bearer token auth
    private ResponseEntity<String> unauthorized(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
        }
        try {
            AccessToken.parse(authHeader.substring(7).trim()).getRequiredContent();
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Token validation failed");
        }
    }
}