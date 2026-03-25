package bigleagues.teams;
/**
 * Class for team CRUD operations
 * @author Dylan Kramer
 */

import bigleagues.auth.AccessToken;
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueCreateDTO;
import bigleagues.teams.TeamRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TeamController {

    private final TeamRepository TeamRepository;

    public TeamController(TeamRepository TeamRepository) {
        this.TeamRepository = TeamRepository;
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
            AccessToken token = AccessToken.parse(tokenString);

            Team response = new Team(teamCreation.teamName(), teamCreation.Sport(), teamCreation.league());

            TeamRepository.save(response);

            return ResponseEntity.ok(response);

        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e);
        }
    }


}
