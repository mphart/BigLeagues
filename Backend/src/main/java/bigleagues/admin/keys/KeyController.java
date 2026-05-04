package bigleagues.admin.keys;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import bigleagues.auth.AccessToken;
import bigleagues.users.Permissions;
import bigleagues.users.User;
import bigleagues.users.UserRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@Tag(name = "Key Management", description = "Secure administrator endpoints for managing and auditing cryptographic keys via SHA-256 hashes")
public class KeyController {

  private static final Logger log = LoggerFactory.getLogger(KeyController.class);

  private final KeyService keyService;
  private final KeyRepository keyRepo;
  private final UserRepository userRepo;

  public KeyController(KeyService keyService, KeyRepository keyRepository, UserRepository userRepo) {
    this.keyService = keyService;
    this.keyRepo = keyRepository;
    this.userRepo = userRepo;
  }

  @Operation(summary = "Get active key fingerprint", description = "Returns the SHA-256 hash and metadata for the currently active key. Requires Global VIEW_KEYS or MANAGE_KEYS permission.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Active key found and returned"),
      @ApiResponse(responseCode = "401", description = "Invalid or expired token"),
      @ApiResponse(responseCode = "403", description = "Lacks permission to view keys"),
      @ApiResponse(responseCode = "404", description = "No active keys found for domain")
  })
  @GetMapping("/admin/keys/{domain}/latest")
  public ResponseEntity<?> getActiveKeyDetails(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "The token domain (e.g., accessToken)") @PathVariable String domain) {

    try {
      User user = AccessToken.getUser(userRepo, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      // Permission Check: VIEW_KEYS or MANAGE_KEYS
      if (!Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.VIEW_KEYS, Permissions.Role.MANAGE_KEYS))) {
        log.warn("GET /admin/keys/{}/latest - forbidden for user '{}'", domain, user.getUsername());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied");
      }

      Optional<KeyEntity> latestOpt = keyRepo.findLatestByDomain(domain);

      if (latestOpt.isPresent()) {
        KeyEntity key = latestOpt.get();
        Map<String, Object> response = new HashMap<>();
        response.put("domain", key.getDomain());
        response.put("keyHash", key.getKeyId());
        response.put("status", "ACTIVE");
        response.put("issuedAt", key.getIat().toString());
        response.put("expiresAt", key.getExp().toString());

        return ResponseEntity.ok(response);
      } else {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No active keys found for domain: " + domain);
      }

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("An unexpected error occurred.");
    }
  }

  @Operation(summary = "Audit a specific key by Hash", description = "Check the status of any key using its fingerprint hash. Requires Global VIEW_KEYS or MANAGE_KEYS permission.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Key audited successfully"),
      @ApiResponse(responseCode = "403", description = "Lacks permission to audit keys"),
      @ApiResponse(responseCode = "404", description = "Key fingerprint not found")
  })
  @GetMapping("/admin/keys/{domain}/key/{keyHash}")
  public ResponseEntity<?> auditKeyByHash(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable String domain,
      @Parameter(description = "The Base64 URL encoded SHA-256 hash of the key") @PathVariable String keyHash) {

    try {
      User user = AccessToken.getUser(userRepo, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      if (!Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.VIEW_KEYS, Permissions.Role.MANAGE_KEYS))) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
      }

      Optional<KeyEntity> keyOpt = keyRepo.findByDomainAndKeyId(domain, keyHash);

      if (keyOpt.isPresent()) {
        KeyEntity key = keyOpt.get();
        boolean isExpired = key.getExp().isBefore(Instant.now());

        Map<String, Object> response = new HashMap<>();
        response.put("keyHash", key.getKeyId());
        response.put("domain", key.getDomain());
        response.put("status", isExpired ? "EXPIRED" : "VALID");
        response.put("expiresAt", key.getExp().toString());
        return ResponseEntity.ok(response);
      } else {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Key fingerprint not found.");
      }

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Audit failed.");
    }
  }

  @Operation(summary = "Force key rotation", description = "Immediately generates and activates a new cryptographic key for the domain. Requires Global MANAGE_KEYS permission.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Key successfully rotated"),
      @ApiResponse(responseCode = "403", description = "Lacks permission to rotate keys")
  })
  @PostMapping("/admin/keys/{domain}/rotate")
  public ResponseEntity<?> rotateKey(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @PathVariable String domain) {

    try {
      User user = AccessToken.getUser(userRepo, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      // Permission Check: Strictly MANAGE_KEYS
      if (!Permissions.check_or(user.getPermissions(), Permissions.requires(Permissions.Role.MANAGE_KEYS))) {
        log.warn("POST /admin/keys/{}/rotate - unauthorized attempt by user '{}'", domain, user.getUsername());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Only Key Managers can rotate keys.");
      }

      KeyEntity newKey = keyService.forceRotateKey(domain);

      Map<String, Object> response = new HashMap<>();
      response.put("message", "Key successfully rotated.");
      response.put("domain", newKey.getDomain());
      response.put("newKeyHash", newKey.getKeyId());
      response.put("expiresAt", newKey.getExp().toString());

      return ResponseEntity.ok(response);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to rotate key.");
    }
  }

  @Operation(summary = "List all keys for a domain", description = "Returns historical list of keys for a domain. Requires Global VIEW_KEYS or MANAGE_KEYS permission.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "List of keys returned")
  })
  @GetMapping("/admin/keys/{domain}")
  public ResponseEntity<?> getAllKeysForDomain(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "The token domain (e.g., accessToken)") @PathVariable String domain) {

    try {
      User user = AccessToken.getUser(userRepo, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      if (!Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.VIEW_KEYS, Permissions.Role.MANAGE_KEYS))) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
      }

      List<KeyEntity> keys = keyRepo.findByDomainOrderByIatDesc(domain);

      if (keys.isEmpty()) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No keys found for domain: " + domain);
      }

      List<Map<String, Object>> responseList = new ArrayList<>();
      Instant now = Instant.now();

      for (KeyEntity key : keys) {
        Map<String, Object> map = new HashMap<>();
        map.put("keyHash", key.getKeyId());
        map.put("status", key.getExp().isBefore(now) ? "EXPIRED" : "VALID");
        map.put("issuedAt", key.getIat().toString());
        map.put("expiresAt", key.getExp().toString());
        responseList.add(map);
      }

      return ResponseEntity.ok(responseList);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to retrieve keys.");
    }
  }

  @Operation(summary = "List all domains and their keys", description = "Returns grouped structure of every domain and its keys. Requires Global VIEW_KEYS or MANAGE_KEYS permission.")
  @GetMapping("/admin/keys")
  public ResponseEntity<?> getAllDomainsAndKeys(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader) {

    try {
      User user = AccessToken.getUser(userRepo, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");

      if (!Permissions.check_or(user.getPermissions(),
          Permissions.requires(Permissions.Role.VIEW_KEYS, Permissions.Role.MANAGE_KEYS))) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
      }

      List<KeyEntity> allKeys = keyRepo.findAll();

      Map<String, List<Map<String, Object>>> groupedResponse = new HashMap<>();
      Instant now = Instant.now();

      for (KeyEntity key : allKeys) {
        groupedResponse.putIfAbsent(key.getDomain(), new ArrayList<>());

        Map<String, Object> map = new HashMap<>();
        map.put("keyHash", key.getKeyId());
        map.put("status", key.getExp().isBefore(now) ? "EXPIRED" : "VALID");
        map.put("issuedAt", key.getIat().toString());
        map.put("expiresAt", key.getExp().toString());

        groupedResponse.get(key.getDomain()).add(map);
      }

      return ResponseEntity.ok(groupedResponse);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to retrieve all domains and keys.");
    }
  }
}
