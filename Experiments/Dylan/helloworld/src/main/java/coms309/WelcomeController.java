//Edited Jan 28th by Dylan Kramer
package coms309;

import org.apache.coyote.BadRequestException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;


@RestController
class WelcomeController {
    //Basic welcome function called when /intro is not specified
    @GetMapping("/")
    public String welcome() {
        return "Hi! I am working in group 2_sc_7. This is my first Springboot Tutorial. PEACE out -Dylan";
    }
    //Added functionality to take in name and major and output that string.
    @GetMapping("/intro/{name}/{major}")
    public String intro(@PathVariable String name,@PathVariable String major) throws BadRequestException {
        return "Hi! My name is " + name + ", my major is " + major;
    }
    //Function that throws exceptions for invalid /intro formats. If they are using /intro, they need to input a
    //Name and major using /intro/{name}/{major}, or an exception is thrown.
    @RequestMapping("/intro/**")
    public String IntroErrorCatch() throws BadRequestException {
        //Throws a BadRequestException with a custom error message, handled by handleBadRequest
        throw new BadRequestException("Invalid /intro format. Use /intro/{name}/{major}");
    }
    //Exception handler for our BadRequestExceptions
    @ExceptionHandler(BadRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleBadRequest(BadRequestException e) {
        return "Bad request: " + e.getMessage();
    }

    //Query parameter
    //Format: /intro?name=Dylan&major=Cybersecurity
    @GetMapping("/intro")
    public String introWithQueryParams(@RequestParam String name, @RequestParam String major){
        return "Hello! " + name + " " + "Your major is: " + major;
    }

}
