package coms309;

import coms309.admin.requests.*;

import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;

@RestController
class ExceptionController {

  @RequestMapping(method = RequestMethod.GET, path = "/oops")
  public String triggerException() {
    System.out.println(MDC.get("rid"));
    throw new RuntimeException("Check to see what happens when an exception is thrown");
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<String> handleError(Exception ex, WebRequest request) {
    String rid = MDC.get("rid");
    Request r = Request.getRequest(rid);
    r.setException(ex);
    return new ResponseEntity<>("An error occured, Request ID: " + rid, HttpStatus.INTERNAL_SERVER_ERROR);
  }
}
