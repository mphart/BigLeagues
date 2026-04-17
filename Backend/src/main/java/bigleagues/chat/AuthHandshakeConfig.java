package bigleagues.chat;
/**
 * Websocket headers only occur during HTTP upgrade, so this class
 * allows me to use my bearer token auth on the chats to effectively pull
 * bearer token without having to do it via a query parameter.
 * @author Dylan Kramer
 */



//TEST CHANGE
import jakarta.websocket.HandshakeResponse;
import jakarta.websocket.server.HandshakeRequest;
import jakarta.websocket.server.ServerEndpointConfig;
import java.util.List;

public class AuthHandshakeConfig extends ServerEndpointConfig.Configurator {
    @Override
    public void modifyHandshake(ServerEndpointConfig config, HandshakeRequest request, HandshakeResponse response) {
        List<String> authHeaders = request.getHeaders().get("Authorization");
        if (authHeaders != null && !authHeaders.isEmpty()) {
            config.getUserProperties().put("Authorization", authHeaders.get(0));
        }
    }
}