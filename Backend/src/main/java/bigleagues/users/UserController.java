package bigleagues.users;

import bigleagues.auth.AccessToken;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;

import bigleagues.leagues.*;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST controller for managing user accounts and profiles.
 * Provides endpoints to create, read, update, and delete users,
 * as well as retrieve data associated with the currently authenticated user.
 *
 * @author Brady Bangasser
 * @author Dylan Kramer
 */
@RestController
@Tag(name = "Users", description = "CRUD operations for users")
public class UserController {

  private final UserRepository userRepository;
  private final LeagueRepository leagueRepository;
  private final LeagueMemberRepository leagueMemberRepository;

  /**
   * Constructs a new {@code UserController} with the specified repositories.
   *
   * @param userRepository   the repository used for user data access operations
   * @param leagueRepository the repository used for league data access operations
   */
  public UserController(UserRepository userRepository, LeagueRepository leagueRepository,
      LeagueMemberRepository leagueMemberRepository) {
    this.userRepository = userRepository;
    this.leagueRepository = leagueRepository;
    this.leagueMemberRepository = leagueMemberRepository;
  }

  @Operation(summary = "Get current user", description = "Returns the profile of the currently authenticated user based on their Bearer token.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Successfully retrieved current user", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"id\": 1, \"username\": \"dkramer1\", \"email\": \"dkramer1@iastate.edu\"}"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or expired token: <reason>"))),
      @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "User not found"))),
      @ApiResponse(responseCode = "400", description = "Malformed token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Malformed token")))
  })
  @GetMapping("/user")
  public ResponseEntity<?> getCurrentUser(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }

    try {
      User user = AccessToken.getUser(userRepository, authHeader);

      if (user == null) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
      }

      UserDTO response = new UserDTO(user.getId(), user.getUsername(), user.getEmail());

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Malformed token");
    }
  }

  @Operation(summary = "Update current user", description = "Updates the username, email, and/or password of the currently authenticated user. To change the password, currentPassword must also be provided.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "User updated successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"id\": 1, \"username\": \"newUsername\", \"email\": \"newemail@iastate.edu\"}"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Invalid or expired token"))),
      @ApiResponse(responseCode = "403", description = "Incorrect current password provided", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Incorrect current password"))),
      @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "User not found"))),
      @ApiResponse(responseCode = "400", description = "Current password missing when updating password, or other bad request", content = @Content(mediaType = "text/plain", examples = @ExampleObject(value = "Current password is required to set a new password"))) })
  @Transactional
  @PutMapping("/user")
  public ResponseEntity<?> updateCurrentUser(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
      @Valid @RequestBody UserUpdateDTO updateRequest) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken token = AccessToken.parse(tokenString);
      Long userId = token.getRequiredContent().getSub();

      User user = userRepository.findById(userId).get();
      if (user == null) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
      }

      boolean isUpdated = false;

      if (updateRequest.username() != null && !updateRequest.username().isBlank()) {
        user.setUsername(updateRequest.username());
        isUpdated = true;
      }

      if (updateRequest.email() != null && !updateRequest.email().isBlank()) {
        user.setEmail(updateRequest.email());
        isUpdated = true;
      }

      if (updateRequest.password() != null && !updateRequest.password().isBlank()) {

        if (updateRequest.currentPassword() == null || updateRequest.currentPassword().isBlank()) {
          return ResponseEntity.status(HttpStatus.BAD_REQUEST)
              .body("Current password is required to set a new password");
        }

        if (!updateRequest.currentPassword().equals(user.getPassword().getPassword())) {
          return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Incorrect current password");
        }

        user.getPassword().setPassword(updateRequest.password());
        isUpdated = true;
      }

      if (isUpdated) {
        userRepository.save(user);
      }

      UserDTO response = new UserDTO(user.getId(), user.getUsername(), user.getEmail());
      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to update profile: " + e.getMessage());
    }
  }

  @Operation(summary = "Create a user", description = "Registers a new user account. Username and email must be unique.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Account created successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"account created successfully\"}"))),
      @ApiResponse(responseCode = "400", description = "Missing required fields, duplicate username, or duplicate email", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Bad request\", \"message\": \"Username already exists.\"}")))
  })
  @Transactional
  @PostMapping(path = "/user")
  public ResponseEntity<Map<String, String>> createUser(@RequestBody UserUpdateDTO req) {
    if (req == null)
      // Returns JSON objects
      return ResponseEntity.badRequest()
          .body(Map.of("error", "Bad request", "message", "Format issues; fill in all fieldsß."));
    if (req.username() == null || req.password() == null || req.email() == null)
      // Returns JSON objects
      return ResponseEntity.badRequest()
          .body(Map.of("error", "Bad request", "message", "Format issues; fill in all fields."));
    // Duplicate username checking
    if (userRepository.existsByUsername(req.username()))
      // Returns JSON objects
      return ResponseEntity.badRequest().body(Map.of("error", "Bad request", "message", "Username already exists."));

    // Duplicate email checking. account won't be created
    if (userRepository.existsByEmail(req.email()))
      // Returns JSON objects
      return ResponseEntity.badRequest().body(Map.of("error", "Bad request", "message", "Email already in use."));
    // Creates a user in userRepo and saves it
    User user = new User(req.name(), req.username(), req.email(), req.state(), req.zipcode());
    // Creates an entry in UserCredentialsrepo, sets username and pass, and saves it
    Password credentials = new Password();
    credentials.setPassword(req.password());
    credentials.setUser(user);
    user.setPassword(credentials);
    user.setUsername(req.username());

    userRepository.save(user); // Gets the user ID
    return ResponseEntity.ok(Map.of("message", "account created successfully"));
  }

  @Operation(summary = "Delete a user", description = "Deletes the user account with the given username.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Account deleted successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Account deleted successfully\"}"))),
      @ApiResponse(responseCode = "404", description = "Username not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"username doesn't exist\"}")))
  })
  // Delete a user using their username
  // Format: DELETE /users/{username}
  @Transactional
  @DeleteMapping(path = "/user/{username}")
  ResponseEntity<Map<String, String>> deleteUser(@PathVariable String username) {
    if (!userRepository.existsByUsername(username)) {
      // Returns a NOT FOUND, meaning username doesn't exist
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "username doesn't exist"));
    }
    userRepository.deleteByUsername(username);
    // Returns JSON object
    return ResponseEntity.ok(Map.of("message", "Account deleted successfully"));
  }

  @Operation(summary = "Delete a user", description = "Deletes the user account currently logged in.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Account deleted successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Account deleted successfully\"}"))),
      @ApiResponse(responseCode = "404", description = "Username not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"username doesn't exist\"}")))
  })
  // Delete a user using their username
  // Format: DELETE /users/{username}
  @Transactional
  @DeleteMapping(path = "/user")
  ResponseEntity<?> deleteCurrentUser(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader) {

    User user = AccessToken.getUser(userRepository, authHeader);

    if (user == null) {
      return ResponseEntity.badRequest().build();
    }

    userRepository.delete(user);

    UserDTO response = new UserDTO(user.getId(), user.getUsername(), user.getEmail());
    return ResponseEntity.ok(response);
  }
}
