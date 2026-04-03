package bigleagues.chat;
/**
 * This class uses our bearer auth to protect the chats.
 * This stops anybody who isn't a registered user from using either chat websockets.
 * It also stops username spoofing as it pulls username from session info
 * @author Dylan Kramer
 */

import bigleagues.auth.AccessToken;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import jakarta.websocket.Session;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class WebSocketAuth {

    private final UserRepository userRepository;

    public WebSocketAuth(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public String requireUsername(Session session) {
        String token = extractToken(session);
        AccessToken accessToken = AccessToken.parse(token);
        Long userId = accessToken.getRequiredContent().getSub();

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new SecurityException("User not found"));

        return user.getUsername();
    }
    //Extracts bearer token from header
    private String extractToken(Session session) {
        //Grabs users session bearer token for auth
        String authHeader = (String) session.getUserProperties().get("Authorization");

        if (authHeader == null || authHeader.isEmpty()) {
            throw new SecurityException("Missing auth token");
        }
        if (!authHeader.startsWith("Bearer ")) {
            throw new SecurityException("Invalid auth header format");
        }

        return authHeader.substring(7).trim();
    }



}
