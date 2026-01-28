//Edited Jan 28th by Dylan Kramer
package coms309;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
class WelcomeController {
    //Basic welcome function called when /intro is not specified
    @GetMapping("/")
    public String welcome() {
        return "Hi! Welcome to Spring 2026 of COMS3090. I am working in group 2_sc_7. This is my first Springboot Tutorial. PEACE out -Dylan";
    }
    // GET /intro?name=Dylan&major=Cybersecurity%20Engineering&year=3
    //This function requires the URL include /intro?name=(NAME)&major=(MAJOR), or will throw an exception
    //The exception will be a "Bad request" and Required request parameter 'name' for method parameter type String is not present | Example: /intro?name=Dylan&major=Cybersecurity%20Engineering&year=2
    //When correct parameters are entered, such as /intro?name=Dylan&major=Cybersecurity%20Engineering&year=3
    //The program will display something like Hi! My name is Dylan, my major is Cybersecurity Engineering, and I'm year 3.
    @GetMapping("/intro")
    public String intro(
            @RequestParam(required = true) String name,
            @RequestParam(required = true) String major,
            @RequestParam(defaultValue = "1") int year
            )
    {
        //Return string for the intro function
        return "Hi! My name is " + name + ", my major is " + major + ", and I'm year " + year + ".";
    }
    //Throws an exception if required parameters are not specified. If you do /intro?name, you will get an
    //exception stating you did not enter your major. If you did /intro, it would say you didn't enter a name.
    //the e.getMessage() grabs the thrown exception, and then I give an example of correct input
    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleBadRequest(Exception e) {
        return "Bad request: " + e.getMessage() + " | Example: /intro?name=Dylan&major=Cybersecurity%20Engineering&year=3";
    }
}
