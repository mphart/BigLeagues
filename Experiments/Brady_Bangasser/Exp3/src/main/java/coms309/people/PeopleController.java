package coms309.people;

import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

@RestController
public class PeopleController {

  public static final HashMap<String, Person> peopleList = new HashMap<>();

  @GetMapping("/people")
  public HashMap<String, Person> getAllPersons() {
    return peopleList;
  }

  @PostMapping("/people")
  public String createPerson(@RequestBody Person person) {
    System.out.println(person);
    peopleList.put(person.getFirstName(), person);
    String s = "New person " + person.getFirstName() + " Saved";
    return s;
  }

  @GetMapping("/people/{firstName}")
  public Person getPerson(@PathVariable String firstName) {
    Person p = peopleList.get(firstName);
    return p;
  }

  @GetMapping("/people/contains")
  public List<Person> getPersonByParam(@RequestParam("name") String name) {
    List<Person> res = new ArrayList<>();
    for (Person p : peopleList.values()) {
      if (p.getFirstName().contains(name) || p.getLastName().contains(name))
        res.add(p);
    }
    return res;
  }

  @PutMapping("/people/{firstName}")
  public Person updatePerson(@PathVariable String firstName, @RequestBody Person p) {
    peopleList.replace(firstName, p);
    return peopleList.get(firstName);
  }

  @DeleteMapping("/people/{firstName}")
  public HashMap<String, Person> deletePerson(@PathVariable String firstName) {
    peopleList.remove(firstName);
    return peopleList;
  }
}
