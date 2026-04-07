package bigleagues.auth;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import bigleagues.users.User;
import bigleagues.users.UserRepository;

// --- Added Swagger Imports ---
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * REST controller responsible for handling user authentication.
 * Provides an endpoint to authenticate users and issue access tokens
 * via Basic Authentication.
 *
 * @author Brady Bangasser
 */
@RestController
@Tag(name = "Authentication", description = "Endpoints for user login and token generation")
public class AuthController {

  @Autowired
  UserRepository ur;

  /**
   * Authenticates a user using Basic Authentication credentials and generates an
   * access token.
   * <p>
   * Expects an {@code Authorization} header in the format:
   * {@code Basic <base64-encoded-credentials>},
   * where the credentials are {@code username:password}.
   */
  @Operation(summary = "Login and retrieve access token", description = "Authenticates a user via Basic Authentication (username:password) and returns a Base64 encoded access token.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Successfully authenticated, token returned"),
      @ApiResponse(responseCode = "400", description = "Invalid Basic Auth format or incorrect credentials"),
      @ApiResponse(responseCode = "401", description = "Missing or invalid Authorization header")
  })
  @GetMapping("/auth/tok")
  public ResponseEntity<String> login(
      @Parameter(description = "Basic Auth header (e.g., 'Basic dXNlcm5hbWU6cGFzc3dvcmQ=')") @RequestHeader(value = org.springframework.http.HttpHeaders.AUTHORIZATION, required = false) String authHeader) {

    if (authHeader == null || !authHeader.toLowerCase().startsWith("basic ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Authorization header");
    }

    try {
      String base64Credentials = authHeader.substring(6).trim();

      byte[] decodedBytes = Base64.getDecoder().decode(base64Credentials);
      String credentials = new String(decodedBytes, StandardCharsets.UTF_8);

      final String[] values = credentials.split(":", 2);

      if (values.length != 2) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid Basic Auth format");
      }

      String username = values[0];
      String password = values[1];

      User user = ur.findByUsername(username);

      if (user != null && user.getPassword().getPassword().equals(password)) {
        return ResponseEntity.ok(new AccessToken(user.getId()).toBase64String());
      } else {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to decode Basic Auth header");
      }

    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to decode Basic Auth header");
    }
  }
}
