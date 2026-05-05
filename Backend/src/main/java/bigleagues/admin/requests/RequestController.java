package bigleagues.admin.requests;

import java.util.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import bigleagues.admin.keys.KeyService;
import bigleagues.auth.AccessToken;
import bigleagues.users.Permissions;
import bigleagues.users.User;
import bigleagues.users.UserRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * REST controller for administrative monitoring of API requests.
 * Provides endpoints to fetch and sort historical or active request records.
 * * @author Brady Bangasser
 */
@RestController
@Tag(name = "Admin Request Monitoring", description = "Administrative endpoints for viewing and sorting historical API request logs")
public class RequestController {

  private static final Logger log = LoggerFactory.getLogger(RequestController.class);

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private KeyService keyService;

  /**
   * Retrieves a specific request record by its unique identifier.
   */
  @Operation(summary = "Get a request by ID", description = "Retrieves a specific API request log. Requires Global VIEW_REQUEST_LOGS permission.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Request record found and returned"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "403", description = "Forbidden - Lacks administrative permission to view logs"),
      @ApiResponse(responseCode = "404", description = "No request with the given ID exists")
  })
  @GetMapping("/admin/requests/{rid}")
  public ResponseEntity<?> getRequest(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "The unique request ID") @PathVariable String rid) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");

      if (!Permissions.check_or(user.getPermissions(), Permissions.requires(Permissions.Role.VIEW_REQUEST_LOGS))) {
        log.warn("GET /admin/requests/{} – forbidden: User '{}' lacks VIEW_REQUEST_LOGS", rid, user.getUsername());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You do not have permission to view request logs");
      }

      Request r = Request.getRequest(rid);
      if (r == null) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Request log not found");
      }

      return ResponseEntity.ok(r);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("An unexpected error occurred");
    }
  }

  /**
   * Retrieves a list of request records with optional filtering and sorting.
   */
  @Operation(summary = "List and filter requests", description = "Retrieves a list of request records. Supports filtering by endpoint and custom sorting. Requires Global VIEW_REQUEST_LOGS permission.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "List of request records successfully retrieved"),
      @ApiResponse(responseCode = "401", description = "Unauthorized"),
      @ApiResponse(responseCode = "403", description = "Forbidden")
  })
  @GetMapping("/admin/requests")
  public ResponseEntity<?> getRequests(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "Sorting direction", schema = @Schema(allowableValues = { "asc",
          "desc" }), example = "asc") @RequestParam(name = "sort", defaultValue = "asc") String sort,
      @Parameter(description = "Property to sort by", schema = @Schema(allowableValues = { "time", "method", "endpoint",
          "status" }), example = "time") @RequestParam(name = "sortBy", defaultValue = "time") String sortBy,
      @Parameter(description = "Optional filter for specific endpoints (e.g., '/auth/tok')") @RequestParam(name = "endpoint", required = false) String endpoint) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");

      if (!Permissions.check_or(user.getPermissions(), Permissions.requires(Permissions.Role.VIEW_REQUEST_LOGS))) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You do not have permission to view request logs");
      }

      Vector<Request> res = new Vector<>();
      for (Map.Entry<String, Request> r : Request.getRequests()) {
        if (endpoint != null && !endpoint.equals(r.getValue().getEndpoint())) {
          continue;
        }
        res.add(r.getValue());
      }

      Comparator<Request> comparator = switch (sortBy) {
        case "method" -> Comparator.comparing(Request::getMethod);
        case "time", "startTime" -> Comparator.comparing(Request::getStartTime);
        case "endTime" -> Comparator.comparing(Request::getEndTime);
        case "id" -> Comparator.comparing(Request::getId);
        case "endpoint" -> Comparator.comparing(Request::getEndpoint);
        case "status" -> Comparator.comparing(Request::getStatus);
        default -> Comparator.comparing(Request::getStartTime);
      };

      res.sort(sort.equals("asc") ? comparator : comparator.reversed());

      log.info("GET /admin/requests – returned {} logs to admin '{}'", res.size(), user.getUsername());
      return ResponseEntity.ok(res);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("An unexpected error occurred");
    }
  }
}
