package bigleagues.leagues;

import org.hibernate.annotations.NotFound;
import org.springframework.data.crossstore.ChangeSetPersister.NotFoundException;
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
  ResponseEntity<?> postLeague(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @RequestBody LeagueCreateDTO leagueCreation) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken token = AccessToken.parse(tokenString);

      User commissioner = userRepository.findById(leagueCreation.commissionerId())
          .orElseThrow(() -> new IllegalArgumentException(
              "User with ID " + leagueCreation.commissionerId() + " does not exist"));
      User createdBy = userRepository.findById(token.getRequiredContent().getSub())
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

  @GetMapping("/league/{id}")
  ResponseEntity<?> getLeague(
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

      League response = leagueRepository.findById(id).orElseThrow(() -> new NotFoundException());

      return ResponseEntity.ok(response);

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

  @Transactional
  @PutMapping("/league/{id}")
  ResponseEntity<League> putLeague(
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
