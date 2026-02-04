package coms309;

import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;

/**
 * Controller used to showcase what happens when an exception is thrown
 *
 * @author Vivek Bengre
 */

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
    return new ResponseEntity<>("An error occured, Request ID: " + MDC.get("rid"), HttpStatus.INTERNAL_SERVER_ERROR);
  }
}
