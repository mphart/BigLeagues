package bigleagues.chat;

/**
 * This class uses our bearer auth to protect the chats.
 * This stops anybody who isn't a registered user from using either chat websockets.
 * It also stops username spoofing as it pulls username from session info
 * @author Dylan Kramer
 */

import bigleagues.admin.keys.KeyService;
import bigleagues.auth.AccessToken;
import bigleagues.leagues.LeagueMemberRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import jakarta.websocket.Session;

import org.springframework.stereotype.Component;

@Component
public class WebSocketAuth {

  private final UserRepository userRepository;
  private final LeagueMemberRepository leagueMemberRepository;
  private final KeyService keyService;

  public WebSocketAuth(UserRepository userRepository, LeagueMemberRepository leagueMemberRepository,
      KeyService keyService) {
    this.userRepository = userRepository;
    this.leagueMemberRepository = leagueMemberRepository;
    this.keyService = keyService;
  }

  public User requireUser(Session session) {
    User user = AccessToken.getUser(userRepository, session.getUserProperties().get("Authorization").toString(),
        keyService);
    return userRepository.findById(user.getId()).orElseThrow(() -> new SecurityException("User not found"));
  }

  public String requireUsername(Session session) {
    return requireUser(session).getUsername();
  }

  public void requireLeagueMembership(Session session, Long leagueId) {
    User user = requireUser(session);

    boolean allowed = leagueMemberRepository.existsByLeague_Id_AndUser_Id(leagueId, user.getId());
    if (!allowed) {
      throw new SecurityException("User is not a member of this league");
    }
  }
}
