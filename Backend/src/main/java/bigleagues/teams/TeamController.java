package bigleagues.teams;

/**
 * Class for team CRUD operations
 * @author Dylan Kramer
 * @author Brady Bangasser
 */

import bigleagues.auth.AccessToken;
import bigleagues.leagues.League;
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
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.http.HttpResponse.ResponseInfo;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@Tag(name = "Teams", description = "CRUD operations for teams")
public class TeamController {

  private final TeamRepository teamRepository;
  private final LeagueRepository leagueRepository;
  private final TeamMemberRepository teamMemberRepository;
  private final UserRepository userRepository;

  public TeamController(TeamRepository teamRepository, LeagueRepository leagueRepository,
      TeamMemberRepository teamMemberRepository, UserRepository userRepository) {
    this.teamRepository = teamRepository;
    this.leagueRepository = leagueRepository;
    this.teamMemberRepository = teamMemberRepository;
    this.userRepository = userRepository;
  }

  @Operation(summary = "Create a team", description = "Creates a new team with a unique name, sport, and valid league ID. Requires a valid Bearer token.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Team created successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"id\": 1, \"name\": \"Hawks\", \"sport\": \"Basketball\", \"leagueId\": 2}"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or expired token"))),
      @ApiResponse(responseCode = "400", description = "Missing required fields, blank fields, duplicate team name, or league not found", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Team name already exists"))),
      @ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "IllegalArgumentException: <reason>")))
  })
  @Transactional
  @PostMapping("/team")
  ResponseEntity<?> postTeam(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @RequestBody TeamCreateDTO teamCreation) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken token = AccessToken.parse(tokenString);

      if (teamCreation.teamName() == null || teamCreation.teamName().isBlank()) {
        throw new IllegalArgumentException("teamName is required");
      }
      if (teamCreation.sport() == null || teamCreation.sport().isBlank()) {
        throw new IllegalArgumentException("sport is required");
      }
      if (teamCreation.leagueId() == null) {
        throw new IllegalArgumentException("leagueId is required");
      }
      // Team name reuse check
      if (teamRepository.findByNameIgnoreCase(teamCreation.teamName()) != null) {
        throw new IllegalArgumentException("Team name already exists");
      }
      // Makes sure league exists
      League league = leagueRepository.findById(teamCreation.leagueId())
          .orElseThrow(() -> new IllegalArgumentException(
              "League with ID " + teamCreation.leagueId() + " does not exist"));

      Team response = new Team(teamCreation.teamName(), teamCreation.sport(), league);

      Team saved = teamRepository.save(response);

      Long creatorUserId = token.getRequiredContent().getSub();
      User creator = userRepository.findById(creatorUserId)
          .orElseThrow(() -> new IllegalArgumentException(
              "User with ID " + creatorUserId + " does not exist"));

      TeamMember ownerMembership = new TeamMember();
      ownerMembership.setTeam(saved);
      ownerMembership.setUser(creator);
      ownerMembership
          .setPermissions(Permissions.requires(Permissions.Role.ADMIN, Permissions.Role.GRANT_ADMIN).toBits());
      teamMemberRepository.save(ownerMembership);

      return ResponseEntity.ok(new TeamResponseDTO(
          saved.getId(),
          saved.getName(),
          saved.getSport(),
          saved.getLeague().getId()));

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(e.getClass().getSimpleName() + ": " + e.getMessage());
    }
  }

  @Operation(summary = "Get team by ID", description = "Returns a team matching the given id. Requires a valid Bearer token.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Successfully retrieved team", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"id\": 1, \"name\": \"Hawks\", \"sport\": \"Basketball\", \"leagueId\": 2}"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or malformed Bearer token"))),
      @ApiResponse(responseCode = "404", description = "No team found with the given name", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Team not found"))),
      @ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Failed to fetch team: <reason>")))
  })
  @GetMapping("/team/{id}")
  public ResponseEntity<?> listTeamByTeamID(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long id) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader);

      if (user == null) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body("Missing or invalid Bearer token");
      }

      // LIST_TEAMS permissions or part of the team

      Optional<Team> team = teamRepository.findById(id);

      if (team.isEmpty()) {
        return ResponseEntity.notFound().build();
      }

      Team fetchedTeam = team.get();

      return ResponseEntity.ok(new TeamResponseDTO(
          fetchedTeam.getId(),
          fetchedTeam.getName(),
          fetchedTeam.getSport(),
          fetchedTeam.getLeague().getId()));
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to fetch team: " + e.getMessage());
    }
  }

  @GetMapping("/team/{id}/members")
  public ResponseEntity<?> listTeamMembersByTeamID(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long id) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader);

      if (user == null) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body("Missing or invalid Bearer token");
      }

      List<TeamMember> tms = teamMemberRepository.findAllByTeam_Id(id);

      return ResponseEntity.ok(tms.stream().map(TeamMember::toDTO));

    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to fetch team: " + e.getMessage());
    }
  }

  @GetMapping("/team/{id}/me")
  public ResponseEntity<?> getSelfInfo(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long id) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader);

      if (user == null) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body("Missing or invalid Bearer token");
      }

      Optional<TeamMember> tms = teamMemberRepository.findByTeam_IdAndUser_Id(id, user.getId());

      if (tms.isEmpty()) {
        return ResponseEntity.notFound().build();
      }

      return ResponseEntity.ok(tms.get().toDTO());

    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to fetch team: " + e.getMessage());
    }
  }

  @GetMapping("/me/teams")
  public ResponseEntity<?> listMyTeams(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader);

      if (user == null) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body("Missing or invalid Bearer token");
      }

      List<Team> teams = teamMemberRepository.findAllTeamsByUserId(user.getId());

      return ResponseEntity.ok(teams.stream().map(Team::toResDTO));

    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to fetch team: " + e.getMessage());
    }
  }

  // GET /teams/{teamName}
  // Allows you to search for a team by team name
  @GetMapping("/team/members/{teamName}")
  public ResponseEntity<?> listTeamMembers(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable String teamName) {
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }

    try {
      String tokenString = authHeader.substring(7).trim();
      AccessToken token = AccessToken.parse(tokenString);
      token.getRequiredContent();
      // Fetches team by team name (NON-CASE-SENSITIVE)
      Team fetchedTeam = teamRepository.findByNameIgnoreCase(teamName);
      if (fetchedTeam == null) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Team not found");
      }
      // Grab all team members from the DB and return it
      return ResponseEntity.ok(teamMemberRepository.findAllByTeam_Id(fetchedTeam.getId()).stream()
          .map(teamMember -> teamMember.getUser()).toList());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body("Failed to fetch team members: " + e.getMessage());
    }
  }

  @Operation(summary = "Add a member to a team", description = "Creates a team membership from a JSON request body. Requires a valid Bearer token.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Team member added successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"userId\": 5, \"username\": \"player1\", \"permission\": \"PLAYER\"}"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or expired token"))),
      @ApiResponse(responseCode = "400", description = "Missing request fields, invalid team, invalid user, or duplicate membership", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "User is already a member of this team"))),
      @ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "IllegalArgumentException: <reason>")))
  })

  @Transactional
  @PostMapping("/team/{teamId}/member")
  ResponseEntity<?> addTeamMember(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long teamId,
      @RequestBody TeamMemberResponseDTO teamMemberCreate) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken.parse(tokenString);

      if (teamMemberCreate.userId() == null) {
        throw new IllegalArgumentException("userId is required");
      }
      if (teamMemberCreate.permissions() == null) {
        throw new IllegalArgumentException("permission is required");
      }

      Team team = teamRepository.findById(teamId)
          .orElseThrow(() -> new IllegalArgumentException("Team with ID " + teamId + " does not exist"));

      User user = userRepository.findById(teamMemberCreate.userId())
          .orElseThrow(() -> new IllegalArgumentException(
              "User with ID " + teamMemberCreate.userId() + " does not exist"));

      if (teamMemberRepository.existsByTeam_IdAndUser_Id(teamId, teamMemberCreate.userId())) {
        throw new IllegalArgumentException("User is already a member of this team");
      }

      TeamMember membership = new TeamMember();
      membership.setTeam(team);
      membership.setUser(user);
      membership.setPermissions(teamMemberCreate.permissions());

      TeamMember savedMembership = teamMemberRepository.save(membership);

      return ResponseEntity.ok(new TeamMemberResponseDTO(
          savedMembership.getUser().getId(),
          savedMembership.getUser().getUsername(),
          savedMembership.getPermissions()));
    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(e.getClass().getSimpleName() + ": " + e.getMessage());
    }
  }

  @Operation(summary = "Update a team", description = "Updates the name and/or sport of an existing team. Team ID and league ID cannot be changed. Requires a valid Bearer token.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Team updated successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"id\": 1, \"name\": \"NewName\", \"sport\": \"Soccer\", \"leagueId\": 2}"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or expired token"))),
      @ApiResponse(responseCode = "400", description = "No fields provided, blank fields, duplicate team name, or team not found", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Team name already exists"))),
      @ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "IllegalArgumentException: <reason>")))
  })
  // PUT mapping for teams to update name or sport
  // CANNOT update leagueID or teamID
  @Transactional
  @PutMapping("/team/{teamID}")
  ResponseEntity<?> teamUpdateByTeamID(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long teamID, @RequestBody TeamCreateDTO teamCreation) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken.parse(tokenString);

      Team response = teamRepository.findById(teamID).orElseThrow(() -> new IllegalArgumentException("" +
          "Team with ID " + teamID + " does not exist"));
      // both fields empty
      if (teamCreation.teamName() == null && teamCreation.sport() == null) {
        throw new IllegalArgumentException("Provide teamName, sport, or both");
      }
      if (teamCreation.teamName() != null) {
        if (teamCreation.teamName().isBlank()) {
          throw new IllegalArgumentException("teamName cannot be blank");
        }

        Team duplicateTeam = teamRepository.findByNameIgnoreCase(teamCreation.teamName());
        if (duplicateTeam != null && !duplicateTeam.getId().equals(teamID)) {
          throw new IllegalArgumentException("Team name already exists");
        }

        response.setName(teamCreation.teamName());
      }

      if (teamCreation.sport() != null) {
        if (teamCreation.sport().isBlank()) {
          throw new IllegalArgumentException("sport cannot be blank");
        }

        response.setSport(teamCreation.sport());
      }

      // save new info to teamRepo
      Team saved = teamRepository.save(response);

      return ResponseEntity.ok(new TeamResponseDTO(
          saved.getId(),
          saved.getName(),
          saved.getSport(),
          saved.getLeague().getId()));

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(e.getClass().getSimpleName() + ": " + e.getMessage());
    }
  }

  @Operation(summary = "Delete a team", description = "Deletes the team with the given ID. Requires a valid Bearer token.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Team deleted successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Deleted successfully\"}"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or malformed Bearer token"))),
      @ApiResponse(responseCode = "400", description = "Team not found with the given ID", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Team with ID 5 does not exist"))),
      @ApiResponse(responseCode = "500", description = "Database or server error during deletion", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Failed to delete team due to database error")))
  })
  // DELETE /teams/{teamID}
  @DeleteMapping("/team/{teamID}")
  public ResponseEntity<?> deleteTeamByTeamID(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long teamID) {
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

    try {
      // Check that team exists then delete it
      Team teamtoDelete = teamRepository.findById(teamID).orElseThrow(() -> new IllegalArgumentException(
          "Team with ID " + teamID + " does not exist"));
      teamRepository.deleteById(teamtoDelete.getId());
      // Return 200 OK on success
      return ResponseEntity.ok(Map.of("message", "Deleted successfully"));
      // Errors in case anything goes wrong
    } catch (DataAccessException e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body("Failed to delete team due to database error");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to delete team: " + e.getMessage());
    }
  }

}
