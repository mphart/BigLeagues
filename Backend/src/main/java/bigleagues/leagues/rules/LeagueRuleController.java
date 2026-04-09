package bigleagues.leagues.rules;

import org.hibernate.annotations.NotFound;
import org.springframework.data.crossstore.ChangeSetPersister.NotFoundException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import bigleagues.auth.AccessToken;
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import jakarta.transaction.Transactional;

import java.util.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * REST Controller for managing the rules and regulations associated with
 * specific leagues.
 * Provides endpoints for creating, retrieving, and updating league-specific
 * rule structures.
 *
 * @author Brady Bangasser
 */
@RestController
@Tag(name = "League Rules", description = "Endpoints for managing rules and regulations of specific leagues")
public class LeagueRuleController {

  /** Repository for performing CRUD operations on LeagueRule entities. */
  private final LeagueRuleRepository leagueRuleRepository;

  /** Repository for accessing user data and validating identity via tokens. */
  private final UserRepository userRepository;

  /**
   * Repository for managing league entities and establishing rule relationships.
   */
  private final LeagueRepository leagueRepository;

  /**
   * Constructs a new LeagueRuleController with required repository dependencies.
   *
   * @param leagueRuleRepository the repository for league rules
   * @param userRepository       the repository for user management
   * @param leagueRepository     the repository for league data
   */
  public LeagueRuleController(LeagueRuleRepository leagueRuleRepository, UserRepository userRepository,
      LeagueRepository leagueRepository) {
    this.leagueRuleRepository = leagueRuleRepository;
    this.userRepository = userRepository;
    this.leagueRepository = leagueRepository;
  }

  /**
   * Creates a new rule for a specific league and persists it to the database.
   * <p>
   * This endpoint requires a valid Bearer token in the Authorization header.
   * It validates the user's existence and maps the provided rule data to the
   * specified league ID.
   * </p>
   */
  @Operation(summary = "Create a new league rule", description = "Adds a new rule to a specific league. Requires Bearer token authentication.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Rule successfully created"),
      @ApiResponse(responseCode = "400", description = "Invalid request data or unexpected error"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "404", description = "League not found")
  })
  @PostMapping("/league/{id}/rule")
  public ResponseEntity<?> postLeagueRule(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "The unique ID of the league receiving the rule") @PathVariable("id") Long leagueId,
      @RequestBody LeagueRuleDTO leagueRuleCreation) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken token = AccessToken.parse(tokenString);

      User user = userRepository.findById(token.getRequiredContent().getSub())
          .orElseThrow(() -> new IllegalArgumentException(
              "User with ID " + token.getRequiredContent().getSub() + " does not exist"));

      // TODO: Authenticate that the user has administrative permissions for this
      // specific league

      Optional<League> l = leagueRepository.findById(leagueId);

      if (l.isEmpty()) {
        throw new NotFoundException();
      }

      LeagueRule lr = new LeagueRule(l.get(), leagueRuleCreation.rule());

      leagueRuleRepository.save(lr);

      return ResponseEntity.ok(leagueRuleCreation);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (NotFoundException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("An unexpected error occurred.");
    }
  }

  /**
   * Retrieves all rules associated with a specific league.
   * <p>
   * This endpoint requires a valid Bearer token in the Authorization header.
   * It validates the user's existence and returns a list of rules for the
   * specified league ID.
   * </p>
   */
  @Operation(summary = "Get a league's rules", description = "Retrieves all rules for a specific league. Requires Bearer token authentication.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Rules successfully retrieved"),
      @ApiResponse(responseCode = "400", description = "Invalid request data or unexpected error"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "404", description = "League not found")
  })
  @GetMapping("/league/{id}/rules")
  public ResponseEntity<?> getLeagueRule(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "The unique ID of the league whose rules are being retrieved") @PathVariable("id") Long leagueId) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken token = AccessToken.parse(tokenString);

      User user = userRepository.findById(token.getRequiredContent().getSub())
          .orElseThrow(() -> new IllegalArgumentException(
              "User with ID " + token.getRequiredContent().getSub() + " does not exist"));

      Optional<League> l = leagueRepository.findById(leagueId);

      if (l.isEmpty()) {
        throw new NotFoundException();
      }

      List<LeagueRule> llr = leagueRuleRepository.findByLeague(l.get());
      List<LeagueRule.LeagueRuleDTO> ret = new ArrayList<>();

      for (LeagueRule lr : llr) {
        ret.add(lr.toDTO());
      }

      return ResponseEntity.ok(ret);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (NotFoundException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("An unexpected error occurred.");
    }
  }

  /**
   * Retrieves a specific rule by its ID.
   * <p>
   * This endpoint requires a valid Bearer token in the Authorization header.
   * It validates the user's existence and fetches the requested rule entity.
   * </p>
   */
  @Operation(summary = "Get a specific league rule", description = "Retrieves a specific rule by its ID. Requires Bearer token authentication.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Rule successfully retrieved"),
      @ApiResponse(responseCode = "400", description = "Invalid request data or unexpected error"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "404", description = "Rule not found")
  })
  @GetMapping("/league/{id}/rule/{rid}")
  public ResponseEntity<?> getLeagueRuleById(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "The unique ID of the league") @PathVariable("id") Long leagueId,
      @Parameter(description = "The unique ID of the rule to retrieve") @PathVariable("rid") Long rid) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken token = AccessToken.parse(tokenString);

      User user = userRepository.findById(token.getRequiredContent().getSub())
          .orElseThrow(() -> new IllegalArgumentException(
              "User with ID " + token.getRequiredContent().getSub() + " does not exist"));

      Optional<LeagueRule> lr = leagueRuleRepository.findById(rid);

      if (lr.isEmpty()) {
        throw new NotFoundException();
      }

      return ResponseEntity.ok(lr.get());

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (NotFoundException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("An unexpected error occurred.");
    }
  }

  /**
   * Deletes a specific rule from a league.
   * <p>
   * This endpoint requires a valid Bearer token in the Authorization header.
   * It validates the user's existence and removes the specified rule from the
   * database.
   * </p>
   */
  @Operation(summary = "Delete a league rule", description = "Deletes a specific rule by its ID. Requires Bearer token authentication.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Rule successfully deleted"),
      @ApiResponse(responseCode = "400", description = "Invalid request data or unexpected error"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "404", description = "Rule not found")
  })
  @DeleteMapping("/league/{id}/rule/{rid}")
  public ResponseEntity<?> deleteLeagueRuleById(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "The unique ID of the league") @PathVariable("id") Long leagueId,
      @Parameter(description = "The unique ID of the rule to delete") @PathVariable("rid") Long rid) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken token = AccessToken.parse(tokenString);

      User user = userRepository.findById(token.getRequiredContent().getSub())
          .orElseThrow(() -> new IllegalArgumentException(
              "User with ID " + token.getRequiredContent().getSub() + " does not exist"));

      Optional<LeagueRule> lr = leagueRuleRepository.findById(rid);

      if (lr.isEmpty()) {
        throw new NotFoundException();
      }

      leagueRuleRepository.delete(lr.get());

      return ResponseEntity.ok(lr);
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (NotFoundException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("An unexpected error occurred.");
    }
  }

  /**
   * Updates an existing rule for a specific league.
   * <p>
   * This endpoint requires a valid Bearer token in the Authorization header.
   * It validates the user's existence and updates the content of the specified
   * rule entity.
   * </p>
   */
  @Operation(summary = "Update a league rule", description = "Updates the content of an existing league rule. Requires Bearer token authentication.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Rule successfully updated"),
      @ApiResponse(responseCode = "400", description = "Invalid request data or unexpected error"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "404", description = "Rule not found")
  })
  @PutMapping("/league/{id}/rule/{rid}")
  public ResponseEntity<?> putLeagueRuleById(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "The unique ID of the league") @PathVariable("id") Long leagueId,
      @Parameter(description = "The unique ID of the rule to update") @PathVariable("rid") Long rid,
      @RequestBody LeagueRuleDTO leagueRuleDTO) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken token = AccessToken.parse(tokenString);

      User user = userRepository.findById(token.getRequiredContent().getSub())
          .orElseThrow(() -> new IllegalArgumentException(
              "User with ID " + token.getRequiredContent().getSub() + " does not exist"));

      Optional<LeagueRule> lr = leagueRuleRepository.findById(rid);

      if (lr.isEmpty()) {
        throw new NotFoundException();
      }

      LeagueRule ulr = lr.get();

      ulr.setRule(leagueRuleDTO.rule());

      leagueRuleRepository.save(ulr);

      return ResponseEntity.ok(lr);
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (NotFoundException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("An unexpected error occurred.");
    }
  }
}
