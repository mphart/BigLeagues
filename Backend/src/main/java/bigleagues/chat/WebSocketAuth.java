package bigleagues.chat;
/**
 * This class uses our bearer auth to protect the chats.
 * This stops anybody who isn't a registered user from using either chat websockets.
 * It also stops username spoofing as it pulls username from session info
 * @author Dylan Kramer
 */

import bigleagues.auth.AccessToken;
import bigleagues.leagues.LeagueMember;
import bigleagues.leagues.LeagueMemberRepository;
import bigleagues.teams.TeamMemberRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import jakarta.websocket.Session;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class WebSocketAuth {

    private final UserRepository userRepository;
    private final LeagueMemberRepository leagueMemberRepository;
    private final TeamMemberRepository teamMemberRepository;

    public WebSocketAuth(UserRepository userRepository, LeagueMemberRepository leagueMemberRepository, TeamMemberRepository teamMemberRepository) {
        this.userRepository = userRepository;
        this.leagueMemberRepository = leagueMemberRepository;
        this.teamMemberRepository = teamMemberRepository;
    }

    public User requireUser(Session session){
        String token = extractToken(session);
        AccessToken accessToken = AccessToken.parse(token);
        Long userID = accessToken.getRequiredContent().getSub();
        return userRepository.findById(userID).orElseThrow(() -> new SecurityException("User not found"));
    }

    public String requireUsername(Session session) {
        return requireUser(session).getUsername();
    }
    //Used in LeagueChatSocket to only allow people of a specific league in that chat
    public void requireLeagueMembership(Session session, Long leagueId) {
        User user = requireUser(session);

        boolean allowed = leagueMemberRepository.existsByLeague_Id_AndUser_Id(leagueId, user.getId());
        if (!allowed) {
            throw new SecurityException("User is not a member of this league");
        }
    }
    //Used in TeamChatSocket to only allow people of a specific team in that chat
    public void requireTeamMembership(Session session, Long teamId) {
        User user = requireUser(session);

        boolean allowed = teamMemberRepository.existsByTeam_IdAndUser_Id(teamId, user.getId());
        if(!allowed) {
            throw new SecurityException("User is not a member of this team");
        }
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
