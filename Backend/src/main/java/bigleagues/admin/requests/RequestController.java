package bigleagues.admin.requests;

import java.util.*;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for administrative monitoring of API requests.
 * Provides endpoints to fetch and sort historical or active request records.
 * 
 * @author Brady Bangasser
 */
@RestController
class RequestController {

  /**
   * Retrieves a specific request record by its unique identifier.
   *
   * @param rid the unique request ID (passed as a path variable)
   * @author Brady Bangasser
   * @return a {@link ResponseEntity} containing the requested {@link Request}
   *         object and an OK status,
   *         or a NOT_FOUND status if no request with the given ID exists
   */
  @GetMapping("/admin/requests/{rid}")
  public ResponseEntity<Request> getRequest(@PathVariable String rid) {
    Request r = Request.getRequest(rid);

    return new ResponseEntity<>(r, r == null ? HttpStatus.NOT_FOUND : HttpStatus.OK);
  }

  /**
   * Retrieves a list of request records with optional filtering and sorting.
   * By default, returns requests sorted chronologically by start time in
   * ascending order.
   *
   * @param sort     the sorting direction, either "asc" for ascending or "desc"
   *                 for descending (defaults to "asc")
   * @param sortBy   the property to sort the requests by, such as "method",
   *                 "time", "startTime",
   *                 "endTime", "id", "endpoint", or "status" (defaults to "time")
   * @param endpoint an optional string to filter the results to only include
   *                 requests made to a specific endpoint
   * @return a {@link ResponseEntity} containing a {@link Vector} of the filtered
   *         and sorted {@link Request} objects
   */
  @GetMapping("/admin/requests")
  public ResponseEntity<Vector<Request>> getRequests(@RequestParam(name = "sort", defaultValue = "asc") String sort,
      @RequestParam(name = "sortBy", defaultValue = "time") String sortBy,
      @RequestParam(name = "endpoint", required = false) String endpoint) {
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
