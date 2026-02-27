package bigleagues.users;

import bigleagues.auth.AccessToken;
import jakarta.validation.Valid;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
public class UserController {

  private final UserRepository userRepository;

  public UserController(UserRepository userRepository) {
    this.userRepository = userRepository;
  }

  @GetMapping("/user")
  public ResponseEntity<?> getCurrentUser(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }

    try {
      String tokenString = authHeader.substring(7);
      AccessToken token = AccessToken.parse(tokenString);

      Long userId = token.getRequiredContent().getSub();

      Optional<User> userOptional = userRepository.findById(userId);

      if (userOptional.isEmpty()) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
      }

      User user = userOptional.get();
      UserDTO response = new UserDTO(user.getId(), user.getUsername(), user.getEmail());

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Malformed token");
    }
  }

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

      Optional<User> userOptional = userRepository.findById(userId);
      if (userOptional.isEmpty()) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
      }

      User user = userOptional.get();
      boolean isUpdated = false;

      if (updateRequest.username() != null && !updateRequest.username().isBlank()) {
        user.setUsername(updateRequest.username());
        isUpdated = true;
      }

      if (updateRequest.email() != null && !updateRequest.email().isBlank()) {
        user.setEmail(updateRequest.email());
        isUpdated = true;
      }

      if (updateRequest.newPassword() != null && !updateRequest.newPassword().isBlank()) {

        if (updateRequest.currentPassword() == null || updateRequest.currentPassword().isBlank()) {
          return ResponseEntity.status(HttpStatus.BAD_REQUEST)
              .body("Current password is required to set a new password");
        }

        if (!updateRequest.currentPassword().equals(user.getPassword().getPassword())) {
          return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Incorrect current password");
        }

        user.getPassword().setPassword(updateRequest.newPassword());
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
}
