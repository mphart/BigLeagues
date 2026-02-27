package bigleagues.auth;

import java.net.http.HttpHeaders;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.annotation.JsonProperty.Access;

import bigleagues.users.User;
import bigleagues.users.UserRepository;

@RestController
public class AuthController {
  @Autowired
  UserRepository ur;

  @GetMapping("/auth/tok")
  public ResponseEntity<String> login(
      @RequestHeader(value = org.springframework.http.HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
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

      Optional<User> user = ur.findByUsername(username);

      if (user.isPresent() && user.get().getPassword().getPassword().equals(password)) {
        return ResponseEntity.ok(new AccessToken(user.get().getId()).toBase64String());
      } else {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to decode Basic Auth header");
      }

    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to decode Basic Auth header");
    }
  }
}
