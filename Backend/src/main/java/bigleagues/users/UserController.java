package bigleagues.users;

import bigleagues.admin.keys.KeyService;
import bigleagues.auth.AccessToken;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;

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

  private final KeyService keyService;
  private final UserRepository userRepository;

  /**
   * Constructs a new {@code UserController} with the specified repositories.
   *
   * @param userRepository the repository used for user data access operations
   * @param keyService     the service used to fetch active JWT keys
   */
  public UserController(UserRepository userRepository, KeyService keyService) {
    this.userRepository = userRepository;
    this.keyService = keyService;
  }

  private ResponseEntity<?> handleAuthException(IllegalArgumentException e) {
    String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
    if (msg.contains("permission") || msg.contains("forbidden") || msg.contains("lack permission")) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", e.getMessage()));
    }
    if (msg.contains("token") || msg.contains("auth") || msg.contains("bearer") || msg.contains("user not found")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", e.getMessage()));
    }
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", e.getMessage()));
  }

  @Operation(summary = "Get current user", description = "Returns the profile of the currently authenticated user based on their Bearer token.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Successfully retrieved current user", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"id\": 1, \"username\": \"dkramer1\", \"email\": \"dkramer1@iastate.edu\"}"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Missing or invalid Bearer token\"}"))),
      @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"User not found\"}")))
  })
  @GetMapping("/user")
  public ResponseEntity<?> getCurrentUser(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);

      if (user == null) {
        throw new IllegalArgumentException("User not found");
      }

      UserDTO response = new UserDTO(user.getId(), user.getUsername(), user.getEmail(), user.getPermissions());
      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(Map.of("message", "Invalid or expired token: " + e.getMessage()));
    } catch (IllegalArgumentException e) {
      return handleAuthException(e);
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", "Unexpected error"));
    }
  }

  @Operation(summary = "Update current user", description = "Updates the username, email, and/or password of the currently authenticated user. To change the password, currentPassword must also be provided.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "User updated successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"id\": 1, \"username\": \"newUsername\", \"email\": \"newemail@iastate.edu\"}"))),
      @ApiResponse(responseCode = "400", description = "Current password missing when updating password, or other bad request", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Current password is required to set a new password\"}"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Missing or invalid Bearer token\"}"))),
      @ApiResponse(responseCode = "403", description = "Incorrect current password provided", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Incorrect current password\"}"))),
      @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"User not found\"}")))
  })
  @Transactional
  @PutMapping("/user")
  public ResponseEntity<?> updateCurrentUser(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
      @Valid @RequestBody UserUpdateDTO updateRequest) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);

      if (user == null) {
        throw new IllegalArgumentException("User not found");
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
          throw new IllegalArgumentException("Current password is required to set a new password");
        }

        if (!updateRequest.currentPassword().equals(user.getPassword().getPassword())) {
          return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Incorrect current password"));
        }

        user.getPassword().setPassword(updateRequest.password());
        isUpdated = true;
      }

      if (isUpdated) {
        userRepository.save(user);
      }

      UserDTO response = new UserDTO(user.getId(), user.getUsername(), user.getEmail(), user.getPermissions());
      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired token"));
    } catch (IllegalArgumentException e) {
      return handleAuthException(e);
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(Map.of("message", "Failed to update profile: " + e.getMessage()));
    }
  }

  @Operation(summary = "Create a user", description = "Registers a new user account. Username and email must be unique.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Account created successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"account created successfully\"}"))),
      @ApiResponse(responseCode = "400", description = "Missing required fields, duplicate username, or duplicate email", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Bad request\", \"message\": \"Username already exists.\"}")))
  })
  @Transactional
  @PostMapping(path = "/user")
  public ResponseEntity<?> createUser(@RequestBody UserUpdateDTO req) {
    if (req == null) {
      return ResponseEntity.badRequest()
          .body(Map.of("error", "Bad request", "message", "Format issues; fill in all fields."));
    }
    if (req.username() == null || req.password() == null || req.email() == null) {
      return ResponseEntity.badRequest()
          .body(Map.of("error", "Bad request", "message", "Format issues; fill in all fields."));
    }

    if (userRepository.existsByUsername(req.username())) {
      return ResponseEntity.badRequest().body(Map.of("error", "Bad request", "message", "Username already exists."));
    }

    if (userRepository.existsByEmail(req.email())) {
      return ResponseEntity.badRequest().body(Map.of("error", "Bad request", "message", "Email already in use."));
    }

    Password credentials = new Password();
    credentials.setPassword(req.password());

    assert req.permissions() != null;
    User user = new User(req.name(), req.username(), req.email(), req.state(), req.zipcode(), req.permissions(),
        credentials);
    credentials.setUser(user);

    userRepository.save(user);
    return ResponseEntity.ok(Map.of("message", "account created successfully"));
  }

  @Operation(summary = "Delete a user by ID", description = "Deletes the user account with the given ID. Requires ADMIN permission.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Account deleted successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Account deleted successfully\"}"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "application/json")),
      @ApiResponse(responseCode = "403", description = "User lacks permission to delete other users", content = @Content(mediaType = "application/json")),
      @ApiResponse(responseCode = "404", description = "User ID not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"User ID doesn't exist\"}")))
  })
  @Transactional
  @DeleteMapping(path = "/user/{id}")
  ResponseEntity<?> deleteUser(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
      @PathVariable Long id) {

    try {
      User caller = AccessToken.getUser(userRepository, authHeader, keyService);

      if (caller == null) {
        throw new IllegalArgumentException("Missing or invalid Bearer token");
      }

      if (!Permissions.check_or(caller.getPermissions(), Permissions.requires(Permissions.Role.ADMIN))) {
        throw new IllegalArgumentException("You lack permission to delete other users.");
      }

      if (!userRepository.existsById(id)) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User ID doesn't exist"));
      }

      userRepository.deleteById(id);
      return ResponseEntity.ok(Map.of("message", "Account deleted successfully"));

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired token"));
    } catch (IllegalArgumentException e) {
      return handleAuthException(e);
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(Map.of("message", "Unexpected error: " + e.getMessage()));
    }
  }

  @Operation(summary = "Delete current user", description = "Deletes the user account currently logged in.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Account deleted successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"id\": 1, \"username\": \"dkramer1\", \"email\": \"dkramer1@iastate.edu\"}"))),
      @ApiResponse(responseCode = "401", description = "Missing, malformed, or expired Bearer token", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Missing or invalid Bearer token\"}"))),
      @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"User not found\"}")))
  })
  @Transactional
  @DeleteMapping(path = "/user")
  ResponseEntity<?> deleteCurrentUser(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);

      if (user == null) {
        throw new IllegalArgumentException("User not found");
      }

      userRepository.deleteById(user.getId());

      UserDTO response = new UserDTO(user.getId(), user.getUsername(), user.getEmail(), user.getPermissions());
      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired token"));
    } catch (IllegalArgumentException e) {
      return handleAuthException(e);
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(Map.of("message", "Unexpected error: " + e.getMessage()));
    }
  }
}
