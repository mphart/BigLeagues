package coms309.auth.session;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SessionController {
    @DeleteMapping("/auth/session/")
    public ResponseEntity<Session> deleteSession(@RequestHeader("Authorization") String token) {
        return ResponseEntity.ok(Session.end(token.substring(7)));
    }
}
