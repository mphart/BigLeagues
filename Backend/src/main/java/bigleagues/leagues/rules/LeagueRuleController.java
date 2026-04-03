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

// --- Added Swagger Imports ---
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
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token")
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

      League l = leagueRepository.getReferenceById(leagueId);
      LeagueRule lr = new LeagueRule(l, leagueRuleCreation.rule());

      leagueRuleRepository.save(lr);

      return ResponseEntity.ok(leagueRuleCreation);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("An unexpected error occurred.");
    }
  }
}
