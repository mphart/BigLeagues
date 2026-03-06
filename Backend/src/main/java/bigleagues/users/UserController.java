package bigleagues.users;

import bigleagues.auth.AccessToken;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class UserController {

  private final UserRepository userRepository;

  public UserController(UserRepository userRepository) {
    this.userRepository = userRepository;
  }

  @GetMapping("/user")
  public ResponseEntity<?> getCurrentUser(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader) {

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

      UserDTO response = new UserDTO(user.getId(), user.getUsername(), user.getEmail());

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Malformed token");
    }
  }

  @Transactional
  @PatchMapping("/user")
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

  @Transactional
  @PostMapping(path = "/users")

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

  // Delete a user using their username
  // Format: DELETE /users/{username}
  @Transactional
  @DeleteMapping(path = "/users/{username}")
  ResponseEntity<Map<String, String>> deleteUser(@PathVariable String username) {
    if (!userRepository.existsByUsername(username)) {
      // Returns a NOT FOUND, meaning username doesn't exist
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "username doesn't exist"));
    }
    userRepository.deleteByUsername(username);
    // Returns JSON object
    return ResponseEntity.ok(Map.of("message", "Account deleted successfully"));
  }

}
