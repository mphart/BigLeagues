package coms309;

import java.util.Vector;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;

@RestController
class WelcomeController {
  private static Vector<NameRequest> people = new Vector<>();

  @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
  public String welcome() {
    StringBuilder html = new StringBuilder();
    html.append("""
        <html>
          <body>
          <h1>Hello and welcome to COMS 309:</h1>
          <br />
        """);

    for (NameRequest n : people) {
      html.append("<li>").append(n.first).append(n.last).append("</li>");
    }

    html.append("""
          </body>
        </html>
        """);

    return html.toString();
  }

  @GetMapping("/{name}")
  public String welcome(@PathVariable String name) {
    return "Hello and welcome to COMS 309: " + name;
  }

  @GetMapping("/{name}/{message}")
  public String welcomeToClass(@PathVariable String name, @PathVariable String message) {
    return "<h1>Hello and Welcome to COMS 309, " + name + ", " + message;
  }

  @PostMapping("/name")
  public NameRequest postName(@RequestBody NameRequest name) {
    people.add(name);
    return name;
  }
}
