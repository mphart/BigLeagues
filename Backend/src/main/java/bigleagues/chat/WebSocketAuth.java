package bigleagues.chat;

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

    private String extractToken(Session session) {
        Map<String, List<String>> params = session.getRequestParameterMap();
        List<String> values = params.get("token");

        if (values == null || values.isEmpty()) {
            throw new SecurityException("Missing websocket token");
        }

        String token = values.get(0);
        if (token == null || token.isBlank()) {
            throw new SecurityException("Missing websocket token");
        }

        return token.trim();
    }
}
