package bigleagues.leagues;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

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
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * REST controller for managing leagues.
 * Provides endpoints to create, retrieve, update, and delete league entities.
 * All endpoints require a valid Bearer token for authorization.
 *
 * @author Brady Bangasser
 */
@RestController
@Tag(name = "League Management", description = "Endpoints for creating, retrieving, updating, and deleting leagues")
public class LeagueController {

  private final UserRepository userRepository;
  private final LeagueRepository leagueRepository;
  private final LeagueMemberRepository leagueMemberRepository;

  public LeagueController(UserRepository userRepository, LeagueRepository leagueRepository,
      LeagueMemberRepository leagueMemberRepository) {
    this.userRepository = userRepository;
    this.leagueRepository = leagueRepository;
    this.leagueMemberRepository = leagueMemberRepository;
  }

  /**
   * Creates a new league.
   */
  @Operation(summary = "Create a new league", description = "Creates a new league and assigns the authenticated user as the creator.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "League successfully created"),
      @ApiResponse(responseCode = "400", description = "Invalid request data or user does not exist"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token")
  })
  @Transactional
  @PostMapping("/league")
  ResponseEntity<?> postLeague(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @RequestBody LeagueCreateDTO leagueCreation) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader);

      if (user == null) {
        return ResponseEntity.status(401).build();
      }

      if (!Permissions.check_or(user.getPermissions(), Permissions.requires(Permissions.Role.CREATE_LEAGUE))) {
        return ResponseEntity.status(403).build();
      }

      User commissioner = (leagueCreation.commissionerId() != user.getId())
          ? userRepository.findById(leagueCreation.commissionerId())
              .orElseThrow(() -> new IllegalArgumentException(
                  "User with ID " + leagueCreation.commissionerId() + " does not exist"))
          : user;
      User createdBy = userRepository.findById(user.getId())
          .orElseThrow(() -> new SecurityException());

      League response = new League(leagueCreation.name(), commissioner, createdBy, leagueCreation.zipcode(),
          leagueCreation.state(), true, leagueCreation.sport());

      leagueRepository.save(response);

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e);
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e);
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e);
    }
  }

  /**
   * Retrieves a specific league by its unique identifier.
   */
  @Operation(summary = "Get a league by ID", description = "Fetches a specific league using its unique ID.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "League found and returned"),
      @ApiResponse(responseCode = "404", description = "League not found"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token")
  })
  @GetMapping("/league/{id}")
  ResponseEntity<?> getLeague(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "ID of the league to retrieve") @PathVariable Long id) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader);

      if (user == null) {
        return ResponseEntity.status(401).build();
      }

      if (!Permissions.check_or(user.getPermissions(), Permissions.requires(Permissions.Role.LIST_LEAGUES))) {
        return ResponseEntity.status(403).build();
      }

      League response = leagueRepository.findById(id).orElseThrow(() -> new NotFoundException());

      return ResponseEntity.ok(response.toDTO());

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e);
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e);
    } catch (NotFoundException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e);
    }
  }

  /**
   * Retrieves a list of leagues, optionally filtered by criteria.
   */
  @Operation(summary = "Get all leagues", description = "Fetches a list of leagues, optionally filtered by zipcode, state, and sport.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Leagues found and returned"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions")
  })
  @GetMapping("/leagues")
  ResponseEntity<?> getLeagues(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "Optional zipcode filter") @RequestParam("zipcode") Optional<Integer> zip,
      @Parameter(description = "Optional state filter") @RequestParam("state") Optional<String> state,
      @Parameter(description = "Optional sport filter") @RequestParam("sport") Optional<String> sport) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader);

      if (user == null) {
        return ResponseEntity.status(401).build();
      }

      if (!Permissions.check_or(user.getPermissions(), Permissions.requires(Permissions.Role.LIST_LEAGUES))) {
        return ResponseEntity.status(403).build();
      }

      List<League> allLeagues = leagueRepository.findAll();

      List<Object> response = allLeagues.stream()
          .filter(league -> zip.isEmpty() || zip.get().equals(league.getZipcode()))
          .filter(league -> state.isEmpty() || state.get().equalsIgnoreCase(league.getState()))
          .filter(league -> sport.isEmpty() || sport.get().equalsIgnoreCase(league.getSport()))
          .map(League::toDTO)
          .collect(Collectors.toList());

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e);
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e);
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e);
    }
  }

  @PostMapping("/league/{leagueId}/member")
  @Transactional
  public ResponseEntity<?> addLeagueMember(
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
      @PathVariable Long leagueId,
      @RequestParam Long userId,
      @RequestParam Long permission) {

    User u = AccessToken.getUser(userRepository, authHeader);

    if (u == null) {
      return ResponseEntity.status(401).build();
    }

    if (!Permissions.check_or(u.getPermissions(), Permissions.requires(Permissions.Role.MODIFY_LEAGUE))) {
      return ResponseEntity.status(403).build();
    }

    League league = leagueRepository.findById(leagueId)
        .orElseThrow(() -> new IllegalArgumentException("League not found"));

    User user = userRepository.findById(userId)
        .orElseThrow(() -> new IllegalArgumentException("User not found"));

    if (leagueMemberRepository.existsByLeague_Id_AndUser_Id(leagueId, userId)) {
      return ResponseEntity.status(HttpStatus.CONFLICT).body("User already in league");
    }

    LeagueMember member = new LeagueMember();
    member.setLeague(league);
    member.setUser(user);
    member.setPermissions(permission);

    leagueMemberRepository.save(member);

    return ResponseEntity.ok().build();
  }

  @Operation(summary = "Update a league", description = "Updates the properties of an existing league. Requires authorization.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "League successfully updated"),
      @ApiResponse(responseCode = "400", description = "Invalid request data"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token")
  })
  @Transactional
  @PutMapping("/league/{id}")
  ResponseEntity<League> putLeague(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "ID of the league to update") @PathVariable Long id,
      @RequestBody LeagueCreateDTO leagueCreation) {
    try {

      User user = AccessToken.getUser(userRepository, authHeader);

      if (user == null) {
        return ResponseEntity.status(401).build();
      }

      Optional<LeagueMember> lm = leagueMemberRepository.findById(user.getId());

      if ((lm.isEmpty()
          || !Permissions.check_or(lm.get().getPermissions(), Permissions.requires(Permissions.Role.MODIFY_LEAGUE)))
          && !Permissions.check_or(user.getPermissions())) {
        return ResponseEntity.status(403).build();
      }

      League response = leagueRepository.findById(id).get();

      User commissioner = userRepository.findById(leagueCreation.commissionerId())
          .orElseThrow(() -> new IllegalArgumentException(
              "User with ID " + leagueCreation.commissionerId() + " does not exist"));

      response.setName(leagueCreation.name());
      response.setCommissioner(commissioner);
      response.setState(leagueCreation.state());
      response.setZipcode(leagueCreation.zipcode());
      response.setSport(leagueCreation.sport());

      leagueRepository.save(response);

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }
  }

  /**
   * Deletes a specific league.
   */
  @Operation(summary = "Delete a league", description = "Deletes a league from the database. Only the commissioner can perform this action.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "League successfully deleted"),
      @ApiResponse(responseCode = "400", description = "Failed to delete league"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Token invalid or user is not the commissioner")
  })
  @DeleteMapping("/league/{id}")
  ResponseEntity<League> deleteLeague(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "ID of the league to delete") @PathVariable Long id) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken token = AccessToken.parse(tokenString);

      if (token == null) {
        throw new SecurityException();
      }

      League response = leagueRepository.findById(id).get();

      // Verify that the user attempting to delete is the league's commissioner
      if (!response.getCommissioner().getId().equals(token.getRequiredContent().getSub())) {
        throw new SecurityException();
      }

      leagueRepository.delete(response);

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }
  }
}
