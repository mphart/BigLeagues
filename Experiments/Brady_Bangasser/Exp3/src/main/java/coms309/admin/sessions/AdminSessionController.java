package coms309.admin.sessions;

import coms309.auth.session.Session;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Comparator;
import java.util.Map;
import java.util.Vector;

@RestController
public class AdminSessionController {
    @DeleteMapping("/admin/sessions/{id}")
    public ResponseEntity<Session> revokeSession(@PathVariable("id") String id) {
        return ResponseEntity.ok(Session.end(id));
    }

    @GetMapping("/admin/sessions/{id}")
    public ResponseEntity<Session> getSession(@PathVariable("id") String id) {
        return ResponseEntity.ok(Session.get(id));
    }

    @GetMapping("/admin/sessions")
    public ResponseEntity<Vector<Session>> getRequests(@RequestParam(name = "sort", defaultValue = "asc") String sort,
                                                       @RequestParam(name = "sortBy", defaultValue = "id") String sortBy) {
        Vector<Session> res = new Vector<>();
        for (Map.Entry<String, Session> r : Session.getSessions()) {
            res.add(r.getValue());
        }

        Comparator<Session> comparator = switch (sortBy) {
            case "user" -> Comparator.comparing(Session::getUsername);
            default -> Comparator.comparing(Session::getId);
        };

        res.sort(sort.equals("asc") ? comparator : comparator.reversed());

        return new ResponseEntity<>(res, HttpStatus.OK);
    }
}
