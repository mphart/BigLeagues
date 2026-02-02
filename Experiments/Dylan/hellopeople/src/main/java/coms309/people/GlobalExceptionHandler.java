package coms309.people;

/**
 * New class I created to handle errors across the entire website/app
 * TESTED to confirm it works! When this code is NOT in place, going to a faulty page (such as /JOHNNY who doesn't exist)
 * //You get an actual error message instead of just a whitelabel error page.
 * @author Dylan Kramer
 */

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

//@ControllerAdvice allows for global exception handling across ALL controllers
//Basically this allows me to handle exceptions thrown by the controller methods
@ControllerAdvice
public class GlobalExceptionHandler {

    //This catches any exception thrown by any of the controllers
    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleAnyException(Exception ex){
        //Returns an error that tells you to see message, then prints out a generic server error (INTERNAL_SERVER_ERROR).
        return new ResponseEntity<>("ERROR: See message: " + ex.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
