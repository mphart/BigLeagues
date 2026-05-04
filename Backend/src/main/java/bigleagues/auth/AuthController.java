package bigleagues.auth;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import bigleagues.admin.keys.KeyEntity;
import bigleagues.admin.keys.KeyService;
import bigleagues.users.User;
import bigleagues.users.UserRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Authentication", description = "Endpoints for user login, token refresh, and logout operations")
public class AuthController {

  @Autowired
  UserRepository ur;

  @Autowired
  RefreshTokenRepository refreshTokenRepo;

  @Autowired
  KeyService keyService;

  @Operation(summary = "Login to retrieve access and refresh tokens", description = "Authenticates a user via Basic Authentication (username:password). Returns a short-lived Access Token and a long-lived Refresh Token.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Successfully authenticated. Tokens returned.", content = @Content(mediaType = "application/json", schema = @Schema(example = "{\n  \"accessToken\": \"eyJraWQiOj...\",\n  \"refreshToken\": \"eyJzdWIiOj...\"\n}"))),
      @ApiResponse(responseCode = "400", description = "Invalid Basic Auth format or incorrect credentials", content = @Content),
      @ApiResponse(responseCode = "401", description = "Missing or invalid Authorization header", content = @Content)
  })
  @RequestMapping(value = "/auth/tok", method = { RequestMethod.GET, RequestMethod.POST })
  public ResponseEntity<?> login(
      @Parameter(description = "Basic Auth header (e.g., 'Basic dXNlcm5hbWU6cGFzc3dvcmQ=')", required = true) @RequestHeader(value = org.springframework.http.HttpHeaders.AUTHORIZATION, required = false) String authHeader) {

    if (authHeader == null || !authHeader.toLowerCase().startsWith("basic ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Authorization header");
    }

    try {
      String base64Credentials = authHeader.substring(6).trim();
      byte[] decodedBytes = Base64.getDecoder().decode(base64Credentials);
      String credentials = new String(decodedBytes, StandardCharsets.UTF_8);
      final String[] values = credentials.split(":", 2);

      if (values.length != 2)
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid Basic Auth format");

      String username = values[0];
      String password = values[1];

      User user = ur.findByUsername(username);

      if (user != null && user.getPassword().getPassword().equals(password)) {
        KeyEntity accessKey = keyService.getActiveKey("accessToken");
        KeyEntity refreshKey = keyService.getActiveKey("refreshToken");

        AccessToken accessToken = new AccessToken(user.getId(), user.getPermissions(), accessKey);
        RefreshToken refreshToken = new RefreshToken(user.getId(), user.getPermissions(), refreshKey);

        String rTokenStr = refreshToken.toBase64String();

        RefreshTokenEntity entity = new RefreshTokenEntity(rTokenStr, user, refreshToken.getExp());
        refreshTokenRepo.save(entity);

        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", accessToken.toBase64String());
        tokens.put("refreshToken", rTokenStr);

        return ResponseEntity.ok(tokens);
      } else {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Incorrect username or password");
      }
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to decode Basic Auth header");
    }
  }

  @Operation(summary = "Refresh Access Token", description = "Exchanges a valid, unexpired Refresh Token for a brand new Access Token. Must be passed as a Bearer token.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Successfully generated new access token", content = @Content(mediaType = "application/json", schema = @Schema(example = "{\n  \"accessToken\": \"eyJraWQiOj...\"\n}"))),
      @ApiResponse(responseCode = "401", description = "Missing, invalid, expired, or revoked Refresh Token", content = @Content),
      @ApiResponse(responseCode = "500", description = "Internal server error during token generation", content = @Content)
  })
  @RequestMapping(value = "/auth/refresh", method = { RequestMethod.GET, RequestMethod.POST })
  public ResponseEntity<?> refreshAccessToken(
      @Parameter(description = "Bearer token containing the Refresh Token (e.g., 'Bearer eyJzdWIiOj...')", required = true) @RequestHeader(value = org.springframework.http.HttpHeaders.AUTHORIZATION, required = false) String authHeader) {

    if (authHeader == null || !authHeader.toLowerCase().startsWith("bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }

    String tokenStr = authHeader.substring(7).trim();

    try {
      RefreshTokenEntity storedToken = refreshTokenRepo.findByToken(tokenStr);
      if (storedToken == null) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Refresh token is unrecognized or revoked");
      }

      RefreshToken parsedToken = RefreshToken.parse(tokenStr, keyService);

      if (parsedToken == null) {
        return ResponseEntity.badRequest().build();
      }

      User user = storedToken.getUser();

      KeyEntity accessKey = keyService.getActiveKey("accessToken");
      AccessToken newAccessToken = new AccessToken(user.getId(), user.getPermissions(), accessKey);

      Map<String, String> response = new HashMap<>();
      response.put("accessToken", newAccessToken.toBase64String());

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      refreshTokenRepo.deleteByToken(tokenStr);
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error processing refresh token");
    }
  }

  @Operation(summary = "Logout user", description = "Revokes a user's active session by deleting their Refresh Token from the database. The client must also discard the tokens locally.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Successfully logged out and token revoked", content = @Content(schema = @Schema(example = "Successfully logged out"))),
      @ApiResponse(responseCode = "401", description = "Missing or invalid Bearer token", content = @Content),
      @ApiResponse(responseCode = "500", description = "Internal server error during logout processing", content = @Content)
  })
  @RequestMapping(value = "/auth/logout", method = { RequestMethod.GET, RequestMethod.POST })
  public ResponseEntity<?> logout(
      @Parameter(description = "Bearer token containing the Refresh Token to revoke", required = true) @RequestHeader(value = org.springframework.http.HttpHeaders.AUTHORIZATION, required = false) String authHeader) {

    if (authHeader == null || !authHeader.toLowerCase().startsWith("bearer ")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
    }

    String tokenStr = authHeader.substring(7).trim();

    try {
      RefreshTokenEntity storedToken = refreshTokenRepo.findByToken(tokenStr);

      if (storedToken != null) {
        refreshTokenRepo.delete(storedToken);
      }

      return ResponseEntity.ok().body("Successfully logged out");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error processing logout");
    }
  }
}
