package coms309.admin.requests;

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
  public ResponseEntity<Vector<Request>> getRequests() {
    Vector<Request> res = new Vector<>();
    for (Map.Entry<String, Request> r : Request.getRequests()) {
      res.add(r.getValue());
    }

    return new ResponseEntity<>(res, HttpStatus.OK);
  }
}
