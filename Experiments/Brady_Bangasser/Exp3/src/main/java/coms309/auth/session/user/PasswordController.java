package coms309.auth.session.user;

import coms309.auth.session.Session;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;

@RestController
public class PasswordController {
    @PatchMapping("/auth/session/user/password/")
    public ResponseEntity<Session> changePassword(@RequestHeader("Authorization") String token, @RequestBody PasswordChange newPassword) {
        Session s = Session.get(token.substring(7));
        s.getUser().setPassword(newPassword.newPassword);
        return ResponseEntity.ok(s);
    }

    @GetMapping("/auth/session/user/password/")
    public ResponseEntity<String> getPassword(@RequestHeader("Authorization") String token) {
        Session s = Session.get(token.substring(7));
        return ResponseEntity.ok(s.getUser().getPassword());
    }
}
