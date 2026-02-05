package coms309.auth;

import coms309.auth.session.Session;
import coms309.people.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController()
class LoginController {
    @PostMapping("/auth/login")
    public ResponseEntity<Session> login(@RequestBody Login login) {
        Person p = PeopleController.peopleList.get(login.username);
        System.out.println("People size: " + PeopleController.peopleList.size());
        if (p == null) {
            return ResponseEntity.notFound().build();
        }

        if (p.getPassword().equals(login.password)) {
            return ResponseEntity.ok(new Session(p));
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}