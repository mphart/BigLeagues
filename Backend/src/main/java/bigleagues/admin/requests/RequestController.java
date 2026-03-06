package bigleagues.admin.requests;

import java.util.*;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
class RequestController {

  @GetMapping("/admin/requests/{rid}")
  public ResponseEntity<Request> getRequest(@PathVariable String rid) {
    Request r = Request.getRequest(rid);

    return new ResponseEntity<>(r, r == null ? HttpStatus.NOT_FOUND : HttpStatus.OK);
  }

  @GetMapping("/admin/requests")
  public ResponseEntity<Vector<Request>> getRequests(@RequestParam(name = "sort", defaultValue = "asc") String sort,
      @RequestParam(name = "sortBy", defaultValue = "time") String sortBy,
      @RequestParam(name = "endpoint") String endpoint) {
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
