package bigleagues.leagues.rules;

import org.springframework.data.crossstore.ChangeSetPersister.NotFoundException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import bigleagues.admin.keys.KeyService;
import bigleagues.auth.AccessToken;
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueMemberRepository;
import bigleagues.leagues.LeagueRepository;
import bigleagues.users.Permissions;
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

  private final LeagueRuleRepository leagueRuleRepository;
  private final UserRepository userRepository;
  private final LeagueRepository leagueRepository;
  private final LeagueMemberRepository leagueMemberRepository;
  private final KeyService keyService;

  public LeagueRuleController(LeagueRuleRepository leagueRuleRepository, UserRepository userRepository,
      LeagueRepository leagueRepository, LeagueMemberRepository leagueMemberRepository, KeyService keyService) {
    this.leagueRuleRepository = leagueRuleRepository;
    this.userRepository = userRepository;
    this.leagueRepository = leagueRepository;
    this.leagueMemberRepository = leagueMemberRepository;
    this.keyService = keyService;
  }

  @Operation(summary = "Create a new league rule", description = "Adds a new rule to a specific league. Requires Global MODIFY_LEAGUE_RULES or League-level MODIFY_LEAGUE permission.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Rule successfully created"),
      @ApiResponse(responseCode = "400", description = "Invalid request data or unexpected error"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "403", description = "Forbidden - Lacks permission to modify this league's rules"),
      @ApiResponse(responseCode = "404", description = "League not found")
  })
  @PostMapping("/league/{id}/rule")
  @Transactional
  public ResponseEntity<?> postLeagueRule(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "The unique ID of the league receiving the rule") @PathVariable("id") Long leagueId,
      @RequestBody LeagueRuleDTO leagueRuleCreation) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
      }

      // Permission Check: Global MODIFY_LEAGUE_RULES or League-level MODIFY_LEAGUE
      boolean hasGlobalPermission = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.MODIFY_LEAGUE_RULES, Permissions.Role.MODIFY_LEAGUE));

      boolean hasLeaguePermission = leagueMemberRepository.findByLeague_IdAndUser_Id(leagueId, user.getId())
          .map(m -> Permissions.check_or(m.getPermissions(), Permissions.requires(Permissions.Role.MODIFY_LEAGUE)))
          .orElse(false);

      if (!hasGlobalPermission && !hasLeaguePermission) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body("You do not have permission to modify this league's rules");
      }

      League l = leagueRepository.findById(leagueId).orElseThrow(NotFoundException::new);
      LeagueRule lr = new LeagueRule(l, leagueRuleCreation.rule());
      leagueRuleRepository.save(lr);

      return ResponseEntity.ok(leagueRuleCreation);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (NotFoundException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body("League not found");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("An unexpected error occurred.");
    }
  }

  @Operation(summary = "Get a league's rules", description = "Retrieves all rules for a specific league. Requires Global VIEW_LEAGUE_RULES or active membership in the league.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Rules successfully retrieved"),
      @ApiResponse(responseCode = "400", description = "Invalid request data or unexpected error"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "403", description = "Forbidden - Lacks permission to view this league's rules"),
      @ApiResponse(responseCode = "404", description = "League not found")
  })
  @GetMapping("/league/{id}/rules")
  public ResponseEntity<?> getLeagueRule(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "The unique ID of the league whose rules are being retrieved") @PathVariable("id") Long leagueId) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
      }

      // Permission Check: Global VIEW_LEAGUE_RULES/LIST_LEAGUES or League Member
      boolean hasGlobalPermission = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.VIEW_LEAGUE_RULES, Permissions.Role.VIEW_LEAGUE,
              Permissions.Role.LIST_LEAGUES));

      boolean isMember = leagueMemberRepository.findByLeague_IdAndUser_Id(leagueId, user.getId()).isPresent();

      if (!hasGlobalPermission && !isMember) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body("You do not have permission to view rules for this league");
      }

      League l = leagueRepository.findById(leagueId).orElseThrow(NotFoundException::new);

      List<LeagueRule> llr = leagueRuleRepository.findByLeague(l);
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
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body("League not found");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("An unexpected error occurred.");
    }
  }

  @Operation(summary = "Get a specific league rule", description = "Retrieves a specific rule by its ID. Requires Global VIEW_LEAGUE_RULES or active membership in the league.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Rule successfully retrieved"),
      @ApiResponse(responseCode = "400", description = "Invalid request data or unexpected error"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "403", description = "Forbidden - Lacks permission to view this league's rules"),
      @ApiResponse(responseCode = "404", description = "Rule not found")
  })
  @GetMapping("/league/{id}/rule/{rid}")
  public ResponseEntity<?> getLeagueRuleById(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "The unique ID of the league") @PathVariable("id") Long leagueId,
      @Parameter(description = "The unique ID of the rule to retrieve") @PathVariable("rid") Long rid) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
      }

      boolean hasGlobalPermission = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.VIEW_LEAGUE_RULES, Permissions.Role.VIEW_LEAGUE,
              Permissions.Role.LIST_LEAGUES));

      boolean isMember = leagueMemberRepository.findByLeague_IdAndUser_Id(leagueId, user.getId()).isPresent();

      if (!hasGlobalPermission && !isMember) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body("You do not have permission to view rules for this league");
      }

      LeagueRule lr = leagueRuleRepository.findById(rid).orElseThrow(NotFoundException::new);
      return ResponseEntity.ok(lr.toDTO());

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (NotFoundException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Rule not found");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("An unexpected error occurred.");
    }
  }

  @Operation(summary = "Delete a league rule", description = "Deletes a specific rule by its ID. Requires Global MODIFY_LEAGUE_RULES or League-level MODIFY_LEAGUE permission.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Rule successfully deleted"),
      @ApiResponse(responseCode = "400", description = "Invalid request data or unexpected error"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "403", description = "Forbidden - Lacks permission to modify this league's rules"),
      @ApiResponse(responseCode = "404", description = "Rule not found")
  })
  @DeleteMapping("/league/{id}/rule/{rid}")
  @Transactional
  public ResponseEntity<?> deleteLeagueRuleById(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "The unique ID of the league") @PathVariable("id") Long leagueId,
      @Parameter(description = "The unique ID of the rule to delete") @PathVariable("rid") Long rid) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
      }

      boolean hasGlobalPermission = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.MODIFY_LEAGUE_RULES, Permissions.Role.MODIFY_LEAGUE));

      boolean hasLeaguePermission = leagueMemberRepository.findByLeague_IdAndUser_Id(leagueId, user.getId())
          .map(m -> Permissions.check_or(m.getPermissions(), Permissions.requires(Permissions.Role.MODIFY_LEAGUE)))
          .orElse(false);

      if (!hasGlobalPermission && !hasLeaguePermission) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body("You do not have permission to delete this league's rules");
      }

      LeagueRule lr = leagueRuleRepository.findById(rid).orElseThrow(NotFoundException::new);
      leagueRuleRepository.delete(lr);

      return ResponseEntity.ok(lr.toDTO());

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (NotFoundException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Rule not found");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("An unexpected error occurred.");
    }
  }

  @Operation(summary = "Update a league rule", description = "Updates the content of an existing league rule. Requires Global MODIFY_LEAGUE_RULES or League-level MODIFY_LEAGUE permission.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Rule successfully updated"),
      @ApiResponse(responseCode = "400", description = "Invalid request data or unexpected error"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "403", description = "Forbidden - Lacks permission to modify this league's rules"),
      @ApiResponse(responseCode = "404", description = "Rule not found")
  })
  @PutMapping("/league/{id}/rule/{rid}")
  @Transactional
  public ResponseEntity<?> putLeagueRuleById(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "The unique ID of the league") @PathVariable("id") Long leagueId,
      @Parameter(description = "The unique ID of the rule to update") @PathVariable("rid") Long rid,
      @RequestBody LeagueRuleDTO leagueRuleDTO) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
      }

      boolean hasGlobalPermission = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.MODIFY_LEAGUE_RULES, Permissions.Role.MODIFY_LEAGUE));

      boolean hasLeaguePermission = leagueMemberRepository.findByLeague_IdAndUser_Id(leagueId, user.getId())
          .map(m -> Permissions.check_or(m.getPermissions(), Permissions.requires(Permissions.Role.MODIFY_LEAGUE)))
          .orElse(false);

      if (!hasGlobalPermission && !hasLeaguePermission) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body("You do not have permission to modify this league's rules");
      }

      LeagueRule lr = leagueRuleRepository.findById(rid).orElseThrow(NotFoundException::new);
      lr.setRule(leagueRuleDTO.rule());
      leagueRuleRepository.save(lr);

      return ResponseEntity.ok(lr.toDTO());

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (NotFoundException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Rule not found");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("An unexpected error occurred.");
    }
  }
}
