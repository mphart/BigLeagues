package bigleagues.leagues;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import bigleagues.auth.AccessToken;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import jakarta.transaction.Transactional;

@RestController
public class LeagueController {

  private final UserRepository userRepository;
  private final LeagueRepository leagueRepository;

  public LeagueController(UserRepository userRepository, LeagueRepository leagueRepository) {
    this.userRepository = userRepository;
    this.leagueRepository = leagueRepository;
  }

  @Transactional
  @PostMapping("/league")
  ResponseEntity<League> postLeague(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @RequestBody LeagueCreateDTO leagueCreation) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken token = AccessToken.parse(tokenString);

      User commissioner = userRepository.getReferenceById(leagueCreation.commissionerId());
      User createdBy = userRepository.getReferenceById(token.getRequiredContent().getSub());

      League response = new League(leagueCreation.name(), commissioner, createdBy, leagueCreation.zipcode(),
          leagueCreation.state(), true, leagueCreation.sport());

      leagueRepository.save(response);

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }
  }

  @GetMapping("/league/{id}")
  ResponseEntity<League> getLeague(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long id) {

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

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }
  }

  @Transactional
  @PatchMapping("/league/{id}")
  ResponseEntity<League> patchLeague(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long id, @RequestBody LeagueCreateDTO leagueCreation) {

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

      response.setName(leagueCreation.name());
      response.setCommissioner(userRepository.getReferenceById(leagueCreation.commissionerId()));
      response.setState(leagueCreation.state());
      response.setZipcode(leagueCreation.zipcode());
      response.setSport(leagueCreation.sport());

      leagueRepository.save(response);

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }
  }

  @DeleteMapping("/league/{id}")
  ResponseEntity<League> deleteLeague(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable Long id) {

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
