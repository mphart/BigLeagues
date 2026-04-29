package bigleagues.leagues;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.crossstore.ChangeSetPersister.NotFoundException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import bigleagues.auth.AccessToken;
import bigleagues.users.Permissions;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import jakarta.transaction.Transactional;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * REST controller for managing leagues.
 *
 * <p>
 * Permission model (three tiers, checked in order):
 * <ol>
 * <li><b>Global (ADMIN)</b> – a user whose global bitmask has the ADMIN bit set
 * bypasses every
 * per-endpoint permission check via {@code Permissions.check_or}.</li>
 * <li><b>Global role</b> – the user's own {@code permissions} bitmask must
 * contain the required
 * role bit (e.g. {@code CREATE_LEAGUE}, {@code LIST_LEAGUES}).</li>
 * <li><b>League-member role</b> – for mutating operations on a specific league
 * the caller's
 * {@link LeagueMember#getPermissions()} bitmask is also accepted as an
 * alternative to the
 * global role, allowing commissioners / trusted members to act without a global
 * grant.</li>
 * </ol>
 *
 * <p>
 * Team-level permissions are not yet enforced here; add a third
 * {@code check_or} branch once
 * the team-member table is available.
 *
 * @author Brady Bangasser
 */
@RestController
@Tag(name = "League Management", description = "Endpoints for creating, retrieving, updating, and deleting leagues")
@SecurityRequirement(name = "bearerAuth")
public class LeagueController {

  private static final Logger log = LoggerFactory.getLogger(LeagueController.class);

  private final UserRepository userRepository;
  private final LeagueRepository leagueRepository;
  private final LeagueMemberRepository leagueMemberRepository;

  public LeagueController(UserRepository userRepository,
      LeagueRepository leagueRepository,
      LeagueMemberRepository leagueMemberRepository) {
    this.userRepository = userRepository;
    this.leagueRepository = leagueRepository;
    this.leagueMemberRepository = leagueMemberRepository;
  }

  // ---------------------------------------------------------------------------
  // POST /league – create a new league
  // ---------------------------------------------------------------------------

  /**
   * Creates a new league and assigns the authenticated user as its creator.
   *
   * <p>
   * <b>Required permission (global):</b> {@code CREATE_LEAGUE} or {@code ADMIN}.
   */
  @Operation(summary = "Create a new league", description = "Creates a new league and assigns the authenticated user as the creator. "
      + "Requires the global CREATE_LEAGUE permission (or ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "League successfully created"),
      @ApiResponse(responseCode = "400", description = "Invalid request body or referenced user does not exist"),
      @ApiResponse(responseCode = "401", description = "Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "403", description = "Authenticated user lacks CREATE_LEAGUE permission")
  })
  @Transactional
  @PostMapping("/league")
  ResponseEntity<?> postLeague(
      @Parameter(description = "Bearer token – format: 'Bearer <token>'") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @RequestBody LeagueCreateDTO leagueCreation) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader);

      if (user == null) {
        log.warn("POST /league – rejected: invalid or expired token");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body("Missing or invalid Bearer token");
      }

      if (!Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.CREATE_LEAGUE))) {
        log.warn("POST /league – forbidden: user '{}' (id={}) lacks CREATE_LEAGUE",
            user.getUsername(), user.getId());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body("You do not have permission to create leagues");
      }

      User commissioner = (leagueCreation.commissionerId() != user.getId())
          ? userRepository.findById(leagueCreation.commissionerId())
              .orElseThrow(() -> new IllegalArgumentException(
                  "User with ID " + leagueCreation.commissionerId() + " does not exist"))
          : user;

      User createdBy = userRepository.findById(user.getId())
          .orElseThrow(SecurityException::new);

      League response = new League(
          leagueCreation.name(), commissioner, createdBy,
          leagueCreation.zipcode(), leagueCreation.state(),
          true, leagueCreation.sport());

      leagueRepository.save(response);

      log.info("POST /league – created league '{}' (id={}) by user '{}' (id={})",
          response.getName(), response.getId(), user.getUsername(), user.getId());

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body("Missing or invalid Bearer token");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      log.error("POST /league – unexpected error", e);
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Unexpected error");
    }
  }

  // ---------------------------------------------------------------------------
  // GET /league/{id} – retrieve a single league
  // ---------------------------------------------------------------------------

  /**
   * Fetches a specific league by its ID.
   *
   * <p>
   * <b>Required permission (global):</b> {@code LIST_LEAGUES} or {@code ADMIN}.
   */
  @Operation(summary = "Get a league by ID", description = "Fetches a specific league using its unique ID. "
      + "Requires the global LIST_LEAGUES permission (or ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "League found and returned"),
      @ApiResponse(responseCode = "401", description = "Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "403", description = "Authenticated user lacks LIST_LEAGUES permission"),
      @ApiResponse(responseCode = "404", description = "League not found")
  })
  @GetMapping("/league/{id}")
  ResponseEntity<?> getLeague(
      @Parameter(description = "Bearer token – format: 'Bearer <token>'") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "Unique ID of the league to retrieve") @PathVariable Long id) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader);

      if (user == null) {
        log.warn("GET /league/{} – rejected: invalid or expired token", id);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body("Missing or invalid Bearer token");
      }

      if (!Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.LIST_LEAGUES))) {
        log.warn("GET /league/{} – forbidden: user '{}' (id={}) lacks LIST_LEAGUES",
            id, user.getUsername(), user.getId());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body("You do not have permission to view leagues");
      }

      League response = leagueRepository.findById(id)
          .orElseThrow(NotFoundException::new);

      log.info("GET /league/{} – returned by user '{}' (id={})",
          id, user.getUsername(), user.getId());

      return ResponseEntity.ok(response.toDTO());

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body("Missing or invalid Bearer token");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (NotFoundException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    } catch (Exception e) {
      log.error("GET /league/{} – unexpected error", id, e);
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Unexpected error");
    }
  }

  // ---------------------------------------------------------------------------
  // GET /leagues – list leagues with optional filters
  // ---------------------------------------------------------------------------

  /**
   * Returns all leagues, optionally filtered by zipcode, state, and/or sport.
   *
   * <p>
   * <b>Required permission (global):</b> {@code LIST_LEAGUES} or {@code ADMIN}.
   */
  @Operation(summary = "Get all leagues", description = "Fetches a list of leagues, optionally filtered by zipcode, state, and sport. "
      + "Requires the global LIST_LEAGUES permission (or ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "League list returned (may be empty)"),
      @ApiResponse(responseCode = "401", description = "Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "403", description = "Authenticated user lacks LIST_LEAGUES permission")
  })
  @GetMapping("/leagues")
  ResponseEntity<?> getLeagues(
      @Parameter(description = "Bearer token – format: 'Bearer <token>'") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "Filter by zipcode (optional)") @RequestParam("zipcode") Optional<Integer> zip,
      @Parameter(description = "Filter by state abbreviation, case-insensitive (optional)") @RequestParam("state") Optional<String> state,
      @Parameter(description = "Filter by sport name, case-insensitive (optional)") @RequestParam("sport") Optional<String> sport) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader);

      if (user == null) {
        log.warn("GET /leagues – rejected: invalid or expired token");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body("Missing or invalid Bearer token");
      }

      if (!Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.LIST_LEAGUES))) {
        log.warn("GET /leagues – forbidden: user '{}' (id={}) lacks LIST_LEAGUES",
            user.getUsername(), user.getId());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body("You do not have permission to list leagues");
      }

      List<Object> response = leagueRepository.findAll().stream()
          .filter(l -> zip.isEmpty() || zip.get().equals(l.getZipcode()))
          .filter(l -> state.isEmpty() || state.get().equalsIgnoreCase(l.getState()))
          .filter(l -> sport.isEmpty() || sport.get().equalsIgnoreCase(l.getSport()))
          .map(League::toDTO)
          .collect(Collectors.toList());

      log.info("GET /leagues – returned {} result(s) to user '{}' (id={}) [zip={}, state={}, sport={}]",
          response.size(), user.getUsername(), user.getId(),
          zip.orElse(null), state.orElse(null), sport.orElse(null));

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body("Missing or invalid Bearer token");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      log.error("GET /leagues – unexpected error", e);
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Unexpected error");
    }
  }

  // ---------------------------------------------------------------------------
  // POST /league/{leagueId}/member – add a member to a league
  // ---------------------------------------------------------------------------

  /**
   * Adds a user to a league with the specified permission bitmask.
   *
   * <p>
   * <b>Required permission (global OR league-member):</b>
   * {@code MODIFY_LEAGUE} or {@code ADMIN} (global), OR the caller already
   * holds {@code MODIFY_LEAGUE} as a member of this specific league.
   */
  @Operation(summary = "Add a member to a league", description = "Adds the specified user to a league with a given permission bitmask. "
      + "Requires MODIFY_LEAGUE at the global level OR at the league-member level (or ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Member successfully added"),
      @ApiResponse(responseCode = "400", description = "League or user not found"),
      @ApiResponse(responseCode = "401", description = "Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "403", description = "Caller lacks MODIFY_LEAGUE permission for this league"),
      @ApiResponse(responseCode = "409", description = "User is already a member of this league")
  })
  @PostMapping("/league/{leagueId}/member")
  @Transactional
  public ResponseEntity<?> addLeagueMember(
      @Parameter(description = "Bearer token – format: 'Bearer <token>'") @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
      @Parameter(description = "ID of the league to add the member to") @PathVariable Long leagueId,
      @Parameter(description = "ID of the user to add") @RequestParam Long userId,
      @Parameter(description = "Permission bitmask to grant the new member (see Permissions.Role)") @RequestParam Long permission) {

    User caller = AccessToken.getUser(userRepository, authHeader);

    if (caller == null) {
      log.warn("POST /league/{}/member – rejected: invalid or expired token", leagueId);
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body("Missing or invalid Bearer token");
    }

    boolean hasGlobalPermission = Permissions.check_or(caller.getPermissions(),
        Permissions.requires(Permissions.Role.MODIFY_LEAGUE));

    Optional<LeagueMember> callerMembership = leagueMemberRepository.findByLeague_IdAndUser_Id(leagueId,
        caller.getId());

    boolean hasLeaguePermission = callerMembership
        .map(lm -> Permissions.check_or(lm.getPermissions(),
            Permissions.requires(Permissions.Role.MODIFY_LEAGUE)))
        .orElse(false);

    if (!hasGlobalPermission && !hasLeaguePermission) {
      log.warn("POST /league/{}/member – forbidden: user '{}' (id={}) lacks MODIFY_LEAGUE",
          leagueId, caller.getUsername(), caller.getId());
      return ResponseEntity.status(HttpStatus.FORBIDDEN)
          .body("You do not have permission to modify this league");
    }

    League league = leagueRepository.findById(leagueId)
        .orElseThrow(() -> new IllegalArgumentException("League not found"));

    User user = userRepository.findById(userId)
        .orElseThrow(() -> new IllegalArgumentException("User not found"));

    if (leagueMemberRepository.existsByLeague_Id_AndUser_Id(leagueId, userId)) {
      log.warn("POST /league/{}/member – conflict: user {} is already a member", leagueId, userId);
      return ResponseEntity.status(HttpStatus.CONFLICT).body("User already in league");
    }

    LeagueMember member = new LeagueMember();
    member.setLeague(league);
    member.setUser(user);
    member.setPermissions(permission);

    leagueMemberRepository.save(member);

    log.info("POST /league/{}/member – user '{}' (id={}) added user {} with permissions={}; actor='{}'",
        leagueId, user.getUsername(), userId, permission, caller.getUsername());

    return ResponseEntity.ok().build();
  }

  // ---------------------------------------------------------------------------
  // PUT /league/{id} – update a league
  // ---------------------------------------------------------------------------

  /**
   * Updates the mutable properties of an existing league.
   *
   * <p>
   * <b>Required permission (global OR league-member):</b>
   * {@code ADMIN} globally, OR {@code MODIFY_LEAGUE} globally, OR
   * the caller holds {@code MODIFY_LEAGUE} as a member of this specific league.
   *
   * <p>
   * <b>Note:</b> the original implementation looked up the caller's
   * {@link LeagueMember} row by {@code user.getId()} which finds by primary key,
   * not by the composite (leagueId, userId) pair. This has been corrected to use
   * {@code findByLeague_IdAndUser_Id}.
   */
  @Operation(summary = "Update a league", description = "Updates the name, commissioner, state, zipcode, and sport of an existing league. "
      + "Requires MODIFY_LEAGUE at the global level OR at the league-member level (or ADMIN).")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "League successfully updated"),
      @ApiResponse(responseCode = "400", description = "Invalid request body or referenced user does not exist"),
      @ApiResponse(responseCode = "401", description = "Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "403", description = "Caller lacks MODIFY_LEAGUE permission for this league"),
      @ApiResponse(responseCode = "404", description = "League not found")
  })
  @Transactional
  @PutMapping("/league/{id}")
  ResponseEntity<?> putLeague(
      @Parameter(description = "Bearer token – format: 'Bearer <token>'") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "ID of the league to update") @PathVariable Long id,
      @RequestBody LeagueCreateDTO leagueCreation) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader);

      if (user == null) {
        log.warn("PUT /league/{} – rejected: invalid or expired token", id);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body("Missing or invalid Bearer token");
      }

      boolean hasGlobalPermission = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.MODIFY_LEAGUE));

      Optional<LeagueMember> lm = leagueMemberRepository.findByLeague_IdAndUser_Id(id, user.getId());

      boolean hasLeaguePermission = lm
          .map(m -> Permissions.check_or(m.getPermissions(),
              Permissions.requires(Permissions.Role.MODIFY_LEAGUE)))
          .orElse(false);

      if (!hasGlobalPermission && !hasLeaguePermission) {
        log.warn("PUT /league/{} – forbidden: user '{}' (id={}) lacks MODIFY_LEAGUE",
            id, user.getUsername(), user.getId());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body("You do not have permission to modify this league");
      }

      League response = leagueRepository.findById(id)
          .orElseThrow(() -> new IllegalArgumentException("League with id " + id + " not found"));

      User commissioner = userRepository.findById(leagueCreation.commissionerId())
          .orElseThrow(() -> new IllegalArgumentException(
              "User with ID " + leagueCreation.commissionerId() + " does not exist"));

      response.setName(leagueCreation.name());
      response.setCommissioner(commissioner);
      response.setState(leagueCreation.state());
      response.setZipcode(leagueCreation.zipcode());
      response.setSport(leagueCreation.sport());

      leagueRepository.save(response);

      log.info("PUT /league/{} – updated by user '{}' (id={})", id, user.getUsername(), user.getId());

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body("Missing or invalid Bearer token");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      log.error("PUT /league/{} – unexpected error", id, e);
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Unexpected error");
    }
  }

  @GetMapping("/me/leagues")
  ResponseEntity<?> getMyLeagues(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader);

      if (user == null) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body("Missing or invalid Bearer token");
      }

      List<League> leagues = leagueMemberRepository.findAllLeaguesByUserId(user.getId());

      return ResponseEntity.ok(leagues.stream().map(League::toDTO));
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body("Missing or invalid Bearer token");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Unexpected error");
    }
  }

  // ---------------------------------------------------------------------------
  // DELETE /league/{id} – delete a league
  // ---------------------------------------------------------------------------

  /**
   * Deletes a league. The caller must be the league's commissioner <b>or</b>
   * hold the global {@code DELETE_UNOWNED_LEAGUE} permission (or {@code ADMIN}).
   *
   * <p>
   * This endpoint intentionally uses {@link AccessToken#parse} directly so
   * that the token's subject claim can be compared against the commissioner ID
   * without an extra database round-trip.
   */
  @Operation(summary = "Delete a league", description = "Deletes a league. The caller must be the league's commissioner, "
      + "hold DELETE_UNOWNED_LEAGUE globally, or be an ADMIN.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "League successfully deleted"),
      @ApiResponse(responseCode = "400", description = "Unexpected error processing request"),
      @ApiResponse(responseCode = "401", description = "Caller is not the commissioner and lacks override permission"),
      @ApiResponse(responseCode = "403", description = "Caller lacks DELETE_UNOWNED_LEAGUE permission"),
      @ApiResponse(responseCode = "404", description = "League not found")
  })
  @DeleteMapping("/league/{id}")
  ResponseEntity<?> deleteLeague(
      @Parameter(description = "Bearer token – format: 'Bearer <token>'") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "ID of the league to delete") @PathVariable Long id) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      log.warn("DELETE /league/{} – rejected: missing or non-Bearer auth header", id);
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body("Missing or invalid Bearer token");
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken token = AccessToken.parse(tokenString);

      if (token == null) {
        log.warn("DELETE /league/{} – rejected: token could not be parsed", id);
        throw new SecurityException("Invalid token");
      }

      League response = leagueRepository.findById(id)
          .orElseThrow(() -> new IllegalArgumentException("League with id " + id + " not found"));

      Long callerId = token.getRequiredContent().getSub();
      boolean isCommissioner = response.getCommissioner().getId().equals(callerId);

      if (!isCommissioner) {
        User caller = userRepository.findById(callerId)
            .orElseThrow(() -> new SecurityException("User not found"));

        if (!Permissions.check_or(caller.getPermissions(),
            Permissions.requires(Permissions.Role.DELETE_UNOWNED_LEAGUE))) {
          log.warn("DELETE /league/{} – forbidden: user (id={}) is not commissioner and lacks DELETE_UNOWNED_LEAGUE",
              id, callerId);
          return ResponseEntity.status(HttpStatus.FORBIDDEN)
              .body("You do not have permission to delete this league");
        }

        log.info("DELETE /league/{} – deleted via DELETE_UNOWNED_LEAGUE by user (id={})", id, callerId);
      } else {
        log.info("DELETE /league/{} – deleted by commissioner (id={})", id, callerId);
      }

      leagueRepository.delete(response);
      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(e.getMessage() != null ? e.getMessage() : "Unauthorized");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    } catch (Exception e) {
      log.error("DELETE /league/{} – unexpected error", id, e);
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Unexpected error");
    }
  }
}
