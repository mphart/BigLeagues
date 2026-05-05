package bigleagues.teams;

import bigleagues.admin.keys.KeyService;
import bigleagues.auth.AccessToken;
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueMemberRepository;
import bigleagues.leagues.LeagueRepository;
import bigleagues.users.Permissions;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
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

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Class for team CRUD operations
 * 
 * @author Dylan Kramer
 * @author Brady Bangasser
 */
@RestController
@Tag(name = "Teams", description = "CRUD operations for teams with contextual permissions")
public class TeamController {

  private static final Logger log = LoggerFactory.getLogger(TeamController.class);

  private final TeamRepository teamRepository;
  private final LeagueRepository leagueRepository;
  private final LeagueMemberRepository leagueMemberRepository;
  private final TeamMemberRepository teamMemberRepository;
  private final UserRepository userRepository;
  private final KeyService keyService;

  public TeamController(TeamRepository teamRepository, LeagueRepository leagueRepository,
      LeagueMemberRepository leagueMemberRepository, TeamMemberRepository teamMemberRepository,
      UserRepository userRepository, KeyService keyService) {
    this.teamRepository = teamRepository;
    this.leagueRepository = leagueRepository;
    this.leagueMemberRepository = leagueMemberRepository;
    this.teamMemberRepository = teamMemberRepository;
    this.userRepository = userRepository;
    this.keyService = keyService;
  }

  @Operation(summary = "Create a team", description = "Requires Global CREATE_TEAM or League-level MODIFY_LEAGUE permission.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Team created successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"id\": 1, \"name\": \"Hawks\", \"sport\": \"Basketball\", \"leagueId\": 2}"))),
      @ApiResponse(responseCode = "401", description = "Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "403", description = "Lacks permission to create teams in this league"),
      @ApiResponse(responseCode = "400", description = "Invalid input or duplicate team name")
  })
  @Transactional
  @PostMapping("/team")
  public ResponseEntity<?> postTeam(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @RequestBody TeamCreateDTO teamCreation) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      if (teamCreation.leagueId() == null)
        throw new IllegalArgumentException("leagueId is required");

      boolean hasGlobalPerm = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.CREATE_TEAM));
      boolean hasLeaguePerm = leagueMemberRepository.findByLeague_IdAndUser_Id(teamCreation.leagueId(), user.getId())
          .map(m -> Permissions.check_or(m.getPermissions(), Permissions.requires(Permissions.Role.MODIFY_LEAGUE)))
          .orElse(false);

      if (!hasGlobalPerm && !hasLeaguePerm) {
        log.warn("POST /team - forbidden: User {} lacks permission to add teams to League {}", user.getId(),
            teamCreation.leagueId());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body("You do not have permission to create a team in this league");
      }

      if (teamCreation.teamName() == null || teamCreation.teamName().isBlank())
        throw new IllegalArgumentException("teamName is required");
      if (teamCreation.sport() == null || teamCreation.sport().isBlank())
        throw new IllegalArgumentException("sport is required");

      if (teamRepository.findByNameIgnoreCase(teamCreation.teamName()) != null) {
        throw new IllegalArgumentException("Team name already exists");
      }

      League league = leagueRepository.findById(teamCreation.leagueId())
          .orElseThrow(
              () -> new IllegalArgumentException("League with ID " + teamCreation.leagueId() + " does not exist"));

      Team saved = teamRepository.save(new Team(teamCreation.teamName(), teamCreation.sport(), league));

      TeamMember ownerMembership = new TeamMember();
      ownerMembership.setTeam(saved);
      ownerMembership.setUser(user);
      ownerMembership
          .setPermissions(Permissions.requires(Permissions.Role.ADMIN, Permissions.Role.GRANT_ADMIN).toBits());
      teamMemberRepository.save(ownerMembership);

      return ResponseEntity
          .ok(new TeamResponseDTO(saved.getId(), saved.getName(), saved.getSport(), saved.getLeague().getId()));

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Unexpected error");
    }
  }

  @Operation(summary = "Get team by ID", description = "Requires Global VIEW_TEAM or active membership in the requested team.")
  @GetMapping("/team/{id}")
  public ResponseEntity<?> listTeamByTeamID(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long id) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      // Permission Check: Global VIEW_TEAM or Team Member
      boolean hasGlobalPerm = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.VIEW_TEAM));
      boolean isMember = teamMemberRepository.findByTeam_IdAndUser_Id(id, user.getId()).isPresent();

      if (!hasGlobalPerm && !isMember) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You do not have permission to view this team");
      }

      Team fetchedTeam = teamRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Team not found"));

      return ResponseEntity.ok(new TeamResponseDTO(fetchedTeam.getId(), fetchedTeam.getName(), fetchedTeam.getSport(),
          fetchedTeam.getLeague().getId()));
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to fetch team");
    }
  }

  @Operation(summary = "Get team members", description = "Requires Global VIEW_TEAM or active membership in the requested team.")
  @GetMapping("/team/{id}/members")
  public ResponseEntity<?> listTeamMembersByTeamID(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long id) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      boolean hasGlobalPerm = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.VIEW_TEAM));
      boolean isMember = teamMemberRepository.findByTeam_IdAndUser_Id(id, user.getId()).isPresent();

      if (!hasGlobalPerm && !isMember) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body("You do not have permission to view this team's roster");
      }

      List<TeamMember> tms = teamMemberRepository.findAllByTeam_Id(id);
      return ResponseEntity.ok(tms.stream().map(TeamMember::toDTO));

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to fetch team members");
    }
  }

  @Operation(summary = "Get my membership details", description = "Returns your specific permissions/role within a requested team.")
  @GetMapping("/team/{id}/me")
  public ResponseEntity<?> getSelfInfo(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long id) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      Optional<TeamMember> tms = teamMemberRepository.findByTeam_IdAndUser_Id(id, user.getId());
      if (tms.isEmpty())
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("You are not a member of this team");

      return ResponseEntity.ok(tms.get().toDTO());
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to fetch info");
    }
  }

  @Operation(summary = "List my teams", description = "Returns a list of all teams the authenticated user belongs to.")
  @GetMapping("/me/teams")
  public ResponseEntity<?> listMyTeams(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      List<Team> teams = teamMemberRepository.findAllByUser_Id(user.getId())
              .stream()
              .map(TeamMember::getTeam)
              .toList();
      return ResponseEntity.ok(teams.stream().map(Team::toResDTO));

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (Exception e) {
      log.error(e.toString());
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to fetch teams");
    }
  }

  @Operation(summary = "Search members by team name", description = "Requires Global VIEW_TEAM or active membership in the requested team.")
  @GetMapping("/team/members/{teamName}")
  public ResponseEntity<?> listTeamMembers(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable String teamName) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      Team fetchedTeam = teamRepository.findByNameIgnoreCase(teamName);
      if (fetchedTeam == null)
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Team not found");

      boolean hasGlobalPerm = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.VIEW_TEAM));
      boolean isMember = teamMemberRepository.findByTeam_IdAndUser_Id(fetchedTeam.getId(), user.getId()).isPresent();

      if (!hasGlobalPerm && !isMember) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body("You do not have permission to view this team's roster");
      }

      return ResponseEntity.ok(teamMemberRepository.findAllByTeam_Id(fetchedTeam.getId()).stream()
          .map(TeamMember::getUser).toList());

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to fetch team members");
    }
  }

  @Operation(summary = "Add a member to a team", description = "Requires Global MODIFY_TEAM or Team-level ADMIN/GRANT_ADMIN permission.")
  @Transactional
  @PostMapping("/team/{teamId}/member")
  public ResponseEntity<?> addTeamMember(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long teamId,
      @RequestBody TeamMemberResponseDTO teamMemberCreate) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      boolean hasGlobalPerm = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.MODIFY_TEAM));
      boolean hasTeamPerm = teamMemberRepository.findByTeam_IdAndUser_Id(teamId, user.getId())
          .map(m -> Permissions.check_or(m.getPermissions(),
              Permissions.requires(Permissions.Role.ADMIN, Permissions.Role.GRANT_ADMIN)))
          .orElse(false);

      if (!hasGlobalPerm && !hasTeamPerm) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body("You do not have permission to modify this team's roster");
      }

      if (teamMemberCreate.userId() == null)
        throw new IllegalArgumentException("userId is required");
      if (teamMemberCreate.permissions() == null)
        throw new IllegalArgumentException("permission is required");

      Team team = teamRepository.findById(teamId)
          .orElseThrow(() -> new IllegalArgumentException("Team does not exist"));
      User targetUser = userRepository.findById(teamMemberCreate.userId())
          .orElseThrow(() -> new IllegalArgumentException("Target user does not exist"));

      if (teamMemberRepository.existsByTeam_IdAndUser_Id(teamId, teamMemberCreate.userId())) {
        throw new IllegalArgumentException("User is already a member of this team");
      }

      TeamMember membership = new TeamMember();
      membership.setTeam(team);
      membership.setUser(targetUser);
      membership.setPermissions(teamMemberCreate.permissions());
      TeamMember savedMembership = teamMemberRepository.save(membership);

      return ResponseEntity.ok(new TeamMemberResponseDTO(
          savedMembership.getUser().getId(),
          savedMembership.getUser().getUsername(),
          savedMembership.getPermissions()));

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to add team member");
    }
  }

  @Operation(summary = "Update a team", description = "Requires Global MODIFY_TEAM or Team-level ADMIN permission.")
  @Transactional
  @PutMapping("/team/{teamID}")
  public ResponseEntity<?> teamUpdateByTeamID(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long teamID,
      @RequestBody TeamCreateDTO teamCreation) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      boolean hasGlobalPerm = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.MODIFY_TEAM));
      boolean hasTeamPerm = teamMemberRepository.findByTeam_IdAndUser_Id(teamID, user.getId())
          .map(m -> Permissions.check_or(m.getPermissions(), Permissions.requires(Permissions.Role.ADMIN)))
          .orElse(false);

      if (!hasGlobalPerm && !hasTeamPerm) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You do not have permission to modify this team");
      }

      Team response = teamRepository.findById(teamID)
          .orElseThrow(() -> new IllegalArgumentException("Team does not exist"));

      if (teamCreation.teamName() == null && teamCreation.sport() == null) {
        throw new IllegalArgumentException("Provide teamName, sport, or both");
      }

      if (teamCreation.teamName() != null) {
        if (teamCreation.teamName().isBlank())
          throw new IllegalArgumentException("teamName cannot be blank");
        Team duplicateTeam = teamRepository.findByNameIgnoreCase(teamCreation.teamName());
        if (duplicateTeam != null && !duplicateTeam.getId().equals(teamID)) {
          throw new IllegalArgumentException("Team name already exists");
        }
        response.setName(teamCreation.teamName());
      }

      if (teamCreation.sport() != null) {
        if (teamCreation.sport().isBlank())
          throw new IllegalArgumentException("sport cannot be blank");
        response.setSport(teamCreation.sport());
      }

      Team saved = teamRepository.save(response);
      return ResponseEntity
          .ok(new TeamResponseDTO(saved.getId(), saved.getName(), saved.getSport(), saved.getLeague().getId()));

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to update team");
    }
  }

  @Operation(summary = "Delete a team", description = "Requires Global DELETE_TEAM or Team-level ADMIN permission.")
  @DeleteMapping("/team/{teamID}")
  public ResponseEntity<?> deleteTeamByTeamID(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long teamID) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      boolean hasGlobalPerm = Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.DELETE_TEAM));
      boolean hasTeamPerm = teamMemberRepository.findByTeam_IdAndUser_Id(teamID, user.getId())
          .map(m -> Permissions.check_or(m.getPermissions(), Permissions.requires(Permissions.Role.ADMIN)))
          .orElse(false);

      if (!hasGlobalPerm && !hasTeamPerm) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You do not have permission to delete this team");
      }

      Team teamToDelete = teamRepository.findById(teamID)
          .orElseThrow(() -> new IllegalArgumentException("Team does not exist"));
      teamRepository.deleteById(teamToDelete.getId());

      return ResponseEntity.ok(Map.of("message", "Deleted successfully"));

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (DataAccessException e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Database error during deletion");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to delete team");
    }
  }
}
