package bigleagues.teams;
/**
 * Class for team CRUD operations
 * @author Dylan Kramer
 */

import bigleagues.auth.AccessToken;
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueRepository;
import jakarta.transaction.Transactional;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class TeamController {

    private final TeamRepository teamRepository;
    private final LeagueRepository leagueRepository;

    public TeamController(TeamRepository teamRepository, LeagueRepository leagueRepository) {
        this.teamRepository = teamRepository;
        this.leagueRepository = leagueRepository;
    }

    @Transactional
    @PostMapping("/teams")
    ResponseEntity<?> postTeam(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
            @RequestBody TeamCreateDTO teamCreation) {

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            String tokenString = authHeader.substring(7);
            AccessToken.parse(tokenString);

            if (teamCreation.teamName() == null || teamCreation.teamName().isBlank()) {
                throw new IllegalArgumentException("teamName is required");
            }
            if (teamCreation.sport() == null || teamCreation.sport().isBlank()) {
                throw new IllegalArgumentException("sport is required");
            }
            if (teamCreation.leagueId() == null) {
                throw new IllegalArgumentException("leagueId is required");
            }
            //Team name reuse check
            if (teamRepository.findByNameIgnoreCase(teamCreation.teamName()) != null) {
                throw new IllegalArgumentException("Team name already exists");
            }

            League league = leagueRepository.findById(teamCreation.leagueId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "League with ID " + teamCreation.leagueId() + " does not exist"));

            Team response = new Team(teamCreation.teamName(), teamCreation.sport(), league);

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

    // GET /teams/{teamName}
    // Allows you to search for a team by team name
    @GetMapping("/teams/{teamName}")
    public ResponseEntity<?> listTeamByTeamID(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
            @PathVariable String teamName) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
        }

        try {
            String tokenString = authHeader.substring(7).trim();
            AccessToken token = AccessToken.parse(tokenString);
            token.getRequiredContent();
            //Fetches team by team name (NON-CASE-SENSITIVE)
            Team fetchedTeam = teamRepository.findByNameIgnoreCase(teamName);
            if (fetchedTeam == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Team not found");
            }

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
    //PUT mapping for teams to update name or sport
    //CANNOT update leagueID or teamID
    @Transactional
    @PutMapping("/teams/{teamID}")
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
            //both fields empty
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

            //save new info to teamRepo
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


    // DELETE /teams/{teamID}
    @DeleteMapping("/teams/{teamID}")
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
            //Check that team exists then delete it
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
