package bigleagues.leagues;

import org.hibernate.annotations.NotFound;
import org.springframework.data.crossstore.ChangeSetPersister.NotFoundException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import bigleagues.auth.AccessToken;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import jakarta.transaction.Transactional;

/**
 * REST controller for managing leagues.
 * Provides endpoints to create, retrieve, update, and delete league entities.
 * All endpoints require a valid Bearer token for authorization.
 *
 * @author Brady Bangasser
 */
@RestController
public class LeagueController {

  private final UserRepository userRepository;
  private final LeagueRepository leagueRepository;
  private final LeagueMemberRepository leagueMemberRepository;

  /**
   * Constructs a new {@code LeagueController} with the required repositories.
   *
   * @param userRepository   the repository for accessing user data
   * @param leagueRepository the repository for accessing league data
   */
  public LeagueController(UserRepository userRepository, LeagueRepository leagueRepository,
      LeagueMemberRepository leagueMemberRepository) {
    this.userRepository = userRepository;
    this.leagueRepository = leagueRepository;
    this.leagueMemberRepository = leagueMemberRepository;
  }

  /**
   * Creates a new league.
   * The authenticated user will be set as the creator of the league.
   *
   * @param authHeader     the Authorization header containing the Bearer token
   * @param leagueCreation a DTO containing the details for the new league,
   *                       including the commissioner's ID
   * @return a {@link ResponseEntity} containing the newly created {@link League},
   *         or an error status (UNAUTHORIZED, BAD_REQUEST) if creation fails
   */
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

  /**
   * Retrieves a specific league by its unique identifier.
   *
   * @param authHeader the Authorization header containing the Bearer token
   * @param id         the unique identifier of the league to retrieve
   * @return a {@link ResponseEntity} containing the requested {@link League},
   *         or an error status (NOT_FOUND, UNAUTHORIZED, BAD_REQUEST) if
   *         retrieval fails
   */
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

  /**
   * Updates an existing league's details.
   * Replaces the specified league's properties with the ones provided in the
   * request body.
   *
   * @param authHeader     the Authorization header containing the Bearer token
   * @param id             the unique identifier of the league to update
   * @param leagueCreation a DTO containing the updated league details
   * @author Brady Bangasser
   * @return a {@link ResponseEntity} containing the updated {@link League},
   *         or an error status if the update fails
   */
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

  /**
   * Deletes a specific league.
   * Only the designated commissioner of the league is authorized to delete it.
   *
   * @param authHeader the Authorization header containing the Bearer token
   * @param id         the unique identifier of the league to delete
   * @return a {@link ResponseEntity} containing the deleted {@link League}
   *         details if successful,
   *         or an UNAUTHORIZED status if the requesting user is not the
   *         commissioner or token is invalid
   */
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

      // Verify that the user attempting to delete is the league's commissioner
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
