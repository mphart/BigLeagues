package bigleagues;

import org.junit.jupiter.api.*;

import bigleagues.games.GameDTO;
import bigleagues.leagues.LeagueDTO;
import bigleagues.leagues.stream.Stream;
import bigleagues.leagues.stream.StreamCreateDTO;
import bigleagues.leagues.stream.StreamDTO;
import bigleagues.stats.GameStatDTO;
import bigleagues.teams.TeamCreateDTO;
import bigleagues.teams.TeamMemberResponseDTO;
import bigleagues.teams.TeamResponseDTO;
import bigleagues.users.UserDTO;
import bigleagues.users.UserUpdateDTO;
import bigleagues.ai.ChatRequest;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class DTORecordsCoverage2SystemTest {

    // ---------- LeagueDTO ----------

    @Test
    @Order(1)
    void testLeagueDTO_accessors() {
        LeagueDTO dto = new LeagueDTO(1L, "Phil_McCracken", 2L,
                "Tough League", "Mud Wrestling", 50010, "IA");
        assertEquals(1L, dto.id());
        assertEquals("Phil_McCracken", dto.commissionerUsername());
        assertEquals(2L, dto.commissionerId());
        assertEquals("Tough League", dto.name());
        assertEquals("Mud Wrestling", dto.sport());
        assertEquals(50010, dto.zipcode());
        assertEquals("IA", dto.state());
    }

    @Test
    @Order(2)
    void testLeagueDTO_equalityAndHash() {
        LeagueDTO a = new LeagueDTO(1L, "u", 2L, "n", "s", 1, "IA");
        LeagueDTO b = new LeagueDTO(1L, "u", 2L, "n", "s", 1, "IA");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    // ---------- GameDTO ----------

    @Test
    @Order(3)
    void testGameDTO_accessors() {
        GameDTO g = new GameDTO(7L, 1L, 100L, 200L, 100L,
                "COMPLETED", "2026-05-05T18:30:00Z", "Stadium A");
        assertEquals(7L, g.id());
        assertEquals(1L, g.leagueID());
        assertEquals(100L, g.team1ID());
        assertEquals(200L, g.team2ID());
        assertEquals(100L, g.winningTeamID());
        assertEquals("COMPLETED", g.status());
        assertEquals("2026-05-05T18:30:00Z", g.time());
        assertEquals("Stadium A", g.location());
    }

    @Test
    @Order(4)
    void testGameDTO_nullWinner() {
        GameDTO g = new GameDTO(7L, 1L, 100L, 200L, null,
                "SCHEDULED", "2026-05-05T18:30:00Z", "TBD");
        assertNull(g.winningTeamID());
    }

    // ---------- GameStatDTO ----------

    @Test
    @Order(5)
    void testGameStatDTO_accessors() {
        GameStatDTO s = new GameStatDTO(11L, 2L, 33L, "points", 22.5);
        assertEquals(11L, s.statID());
        assertEquals(2L, s.gameID());
        assertEquals(33L, s.userID());
        assertEquals("points", s.statName());
        assertEquals(22.5, s.statValue());
    }

    @Test
    @Order(6)
    void testGameStatDTO_nullUserId() {
        GameStatDTO s = new GameStatDTO(11L, 2L, null, "team_score", 88.0);
        assertNull(s.userID());
    }

    // ---------- TeamCreateDTO / TeamResponseDTO / TeamMemberResponseDTO ----------

    @Test
    @Order(7)
    void testTeamCreateDTO_accessors() {
        TeamCreateDTO dto = new TeamCreateDTO("Goon Squad", "Football", 7L);
        assertEquals("Goon Squad", dto.teamName());
        assertEquals("Football", dto.sport());
        assertEquals(7L, dto.leagueId());
    }

    @Test
    @Order(8)
    void testTeamResponseDTO_accessors() {
        TeamResponseDTO r = new TeamResponseDTO(99L, "Goon Squad", "Football", 7L);
        assertEquals(99L, r.id());
        assertEquals("Goon Squad", r.name());
        assertEquals("Football", r.sport());
        assertEquals(7L, r.leagueId());
    }

    @Test
    @Order(9)
    void testTeamMemberResponseDTO_accessors() {
        TeamMemberResponseDTO m = new TeamMemberResponseDTO(13L, "Mike_Hunt", 4L);
        assertEquals(13L, m.userId());
        assertEquals("Mike_Hunt", m.username());
        assertEquals(4L, m.permissions());
    }

    // ---------- StreamDTO / StreamCreateDTO ----------

    @Test
    @Order(10)
    void testStreamDTO_accessors() {
        Instant start = Instant.parse("2026-05-05T18:00:00Z");
        Instant end = Instant.parse("2026-05-05T20:00:00Z");
        StreamDTO dto = new StreamDTO(
                "01HXYZ", "100", "200", 7L, Stream.GameStatus.IN_PROGRESS,
                1234L, start, end);
        assertEquals("01HXYZ", dto.id());
        assertEquals("100", dto.leagueId());
        assertEquals("200", dto.gameId());
        assertEquals(Stream.GameStatus.IN_PROGRESS, dto.status());
        assertEquals(1234L, dto.clockTime());
        assertEquals(start, dto.actualStartTime());
        assertEquals(end, dto.endTime());
    }

    @Test
    @Order(11)
    void testStreamDTO_nullGameId() {
        StreamDTO dto = new StreamDTO(
                "id", "1", null, null, Stream.GameStatus.SCHEDULED,
                null, null, null);
        assertNull(dto.gameId());
        assertNull(dto.clockTime());
        assertNull(dto.actualStartTime());
        assertNull(dto.endTime());
    }

    @Test
    @Order(12)
    void testStreamCreateDTO_accessors() {
        Instant start = Instant.parse("2026-05-05T18:00:00Z");
        Instant end = Instant.parse("2026-05-05T20:00:00Z");
        StreamCreateDTO dto = new StreamCreateDTO(42L, start, end);
        assertEquals(42L, dto.gameId());
        assertEquals(start, dto.actualStartTime());
        assertEquals(end, dto.endTime());
    }

    @Test
    @Order(13)
    void testStreamCreateDTO_equality() {
        Instant start = Instant.parse("2026-05-05T18:00:00Z");
        StreamCreateDTO a = new StreamCreateDTO(1L, start, null);
        StreamCreateDTO b = new StreamCreateDTO(1L, start, null);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    // ---------- UserDTO / UserUpdateDTO ----------

    @Test
    @Order(14)
    void testUserDTO_accessors() {
        UserDTO d = new UserDTO(1L, "Mike_Litoris", "ml@x.com", 7L);
        assertEquals(1L, d.id());
        assertEquals("Mike_Litoris", d.username());
        assertEquals("ml@x.com", d.email());
        assertEquals(7L, d.permissions());
    }

    @Test
    @Order(15)
    void testUserUpdateDTO_accessors() {
        UserUpdateDTO u = new UserUpdateDTO(
                "Hugh_Jass", "hugh@jass.com", "currentPw",
                "Hugh Jass", 50010, "IA", 4L, "newpassword12");
        assertEquals("Hugh_Jass", u.username());
        assertEquals("hugh@jass.com", u.email());
        assertEquals("currentPw", u.currentPassword());
        assertEquals("Hugh Jass", u.name());
        assertEquals(50010, u.zipcode());
        assertEquals("IA", u.state());
        assertEquals(4L, u.permissions());
        assertEquals("newpassword12", u.password());
    }

    @Test
    @Order(16)
    void testUserUpdateDTO_equalityAndHash() {
        UserUpdateDTO a = new UserUpdateDTO(
                "u", "e@x.com", "c", "n", 1, "s", 0L, "newpassword12");
        UserUpdateDTO b = new UserUpdateDTO(
                "u", "e@x.com", "c", "n", 1, "s", 0L, "newpassword12");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    // ---------- ChatRequest record ----------

    @Test
    @Order(17)
    void testChatRequest_blankConversationId() {
        ChatRequest req = new ChatRequest("", "msg only");
        assertEquals("", req.conversationId());
        assertEquals("msg only", req.message());
    }

    @Test
    @Order(18)
    void testChatRequest_nullValuesAccepted() {
        ChatRequest req = new ChatRequest(null, null);
        assertNull(req.conversationId());
        assertNull(req.message());
    }

    // ---------- Cross-DTO toString smoke ----------

    @Test
    @Order(19)
    void testDTOs_toStringNotEmpty() {
        assertFalse(new LeagueDTO(1L, "u", 2L, "n", "s", 1, "IA").toString().isEmpty());
        assertFalse(new GameDTO(1L, 1L, 1L, 1L, null, "S", "t", "loc").toString().isEmpty());
        assertFalse(new GameStatDTO(1L, 1L, 1L, "n", 1.0).toString().isEmpty());
        assertFalse(new TeamCreateDTO("n", "s", 1L).toString().isEmpty());
        assertFalse(new UserDTO(1L, "u", "e@x.com", 0L).toString().isEmpty());
    }
}