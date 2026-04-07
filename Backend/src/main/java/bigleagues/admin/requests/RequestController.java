package bigleagues.admin.requests;

import java.util.*;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// --- Added Swagger Imports ---
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
class RequestController {

  /**
   * Retrieves a specific request record by its unique identifier.
   */
  @Operation(summary = "Get a request by ID", description = "Retrieves a specific API request log by its unique identifier.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Request record found and returned"),
      @ApiResponse(responseCode = "404", description = "No request with the given ID exists")
  })
  @GetMapping("/admin/requests/{rid}")
  public ResponseEntity<Request> getRequest(
      @Parameter(description = "The unique request ID") @PathVariable String rid) {

    Request r = Request.getRequest(rid);

    return new ResponseEntity<>(r, r == null ? HttpStatus.NOT_FOUND : HttpStatus.OK);
  }

  /**
   * Retrieves a list of request records with optional filtering and sorting.
   * By default, returns requests sorted chronologically by start time in
   * ascending order.
   */
  @Operation(summary = "List and filter requests", description = "Retrieves a list of request records. Supports filtering by endpoint and custom sorting.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "List of request records successfully retrieved")
  })
  @GetMapping("/admin/requests")
  public ResponseEntity<Vector<Request>> getRequests(
      @Parameter(description = "Sorting direction (e.g., 'asc' or 'desc')", example = "asc") @RequestParam(name = "sort", defaultValue = "asc") String sort,

      @Parameter(description = "Property to sort by (e.g., 'time', 'method', 'endpoint', 'status')", example = "time") @RequestParam(name = "sortBy", defaultValue = "time") String sortBy,

      @Parameter(description = "Optional filter to only include requests made to a specific endpoint (e.g., '/auth/tok')") @RequestParam(name = "endpoint", required = false) String endpoint) {

    Vector<Request> res = new Vector<>();
    for (Map.Entry<String, Request> r : Request.getRequests()) {
      if (endpoint != null) {
        if (!endpoint.equals(r.getValue().getEndpoint()))
          continue;
      }
      res.add(r.getValue());
    }

    Comparator<Request> comparator = switch (sortBy) {
      case "method" -> Comparator.comparing(Request::getMethod);
      case "time" -> Comparator.comparing(Request::getStartTime);
      case "startTime" -> Comparator.comparing(Request::getStartTime);
      case "endTime" -> Comparator.comparing(Request::getEndTime);
      case "id" -> Comparator.comparing(Request::getId);
      case "endpoint" -> Comparator.comparing(Request::getEndpoint);
      case "status" -> Comparator.comparing(Request::getStatus);
      default -> Comparator.comparing(Request::getStartTime);
    };

    res.sort(sort.equals("asc") ? comparator : comparator.reversed());

    return new ResponseEntity<>(res, HttpStatus.OK);
  }
}
