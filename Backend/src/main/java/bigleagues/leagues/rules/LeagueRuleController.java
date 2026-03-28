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

@RestController
public class LeagueRuleController {
  private LeagueRuleRepository leagueRuleRepository;
  private UserRepository userRepository;
  private LeagueRepository leagueRepository;

  public LeagueRuleController(LeagueRuleRepository leagueRuleRepository, UserRepository userRepository,
      LeagueRepository leagueRepository) {
    this.leagueRuleRepository = leagueRuleRepository;
    this.userRepository = userRepository;
    this.leagueRepository = leagueRepository;
  }

  @PostMapping("/league/:id/rule")
  ResponseEntity<?> postLeagueRule(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable("id") Long leagueId,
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

      // TODO authenticate user

      League l = leagueRepository.getReferenceById(leagueId);
      LeagueRule lr = new LeagueRule(l, leagueRuleCreation.rule());

      leagueRuleRepository.save(lr);

      return ResponseEntity.ok(leagueRuleCreation);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e);
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e);
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e);
    }
  }
}
