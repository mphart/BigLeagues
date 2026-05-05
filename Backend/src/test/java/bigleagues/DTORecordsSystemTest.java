package bigleagues;

import org.junit.jupiter.api.*;

import bigleagues.users.UserDTO;
import bigleagues.users.UserUpdateDTO;
import bigleagues.games.GameDTO;
import bigleagues.teams.TeamCreateDTO;
import bigleagues.teams.TeamResponseDTO;
import bigleagues.teams.TeamMemberResponseDTO;
import bigleagues.leagues.LeagueDTO;
import bigleagues.leagues.LeagueCreateDTO;
import bigleagues.leagues.LeagueResponseDTO;
import bigleagues.leagues.MemberResponseDTO;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class DTORecordsSystemTest {

    @Test
    @Order(1)
    void testUserDTOAccessorsAndEquality() {
        UserDTO a = new UserDTO(1L, "Phil_Morbuts", "phil@itchybutt.com", 0L);
        assertEquals(1L, a.id());
        assertEquals("Phil_Morbuts", a.username());
        assertEquals("phil@itchybutt.com", a.email());
        assertEquals(0L, a.permissions());

        UserDTO twin = new UserDTO(1L, "Phil_Morbuts", "phil@itchybutt.com", 0L);
        assertEquals(a, twin, "Identical records should be equal");
        assertEquals(a.hashCode(), twin.hashCode());

        UserDTO different = new UserDTO(2L, "Phil_Morbuts", "phil@itchybutt.com", 0L);
        assertNotEquals(a, different);
    }

    @Test
    @Order(2)
    void testUserUpdateDTOAccessors() {
        UserUpdateDTO upd = new UserUpdateDTO(
                "Anita_Bath", "anita@bath.com", "oldPass",
                "Anita Bath", 12345, "IA", 0L, "newSecurePass");

        assertEquals("Anita_Bath", upd.username());
        assertEquals("anita@bath.com", upd.email());
        assertEquals("oldPass", upd.currentPassword());
        assertEquals("Anita Bath", upd.name());
        assertEquals(12345, upd.zipcode());
        assertEquals("IA", upd.state());
        assertEquals(0L, upd.permissions());
        assertEquals("newSecurePass", upd.password());
    }

    @Test
    @Order(3)
    void testGameDTOAccessors() {
        GameDTO dto = new GameDTO(
                10L, 20L, 30L, 40L, 30L, "COMPLETED",
                "2030-06-01T18:00:00Z", "State Pen");

        assertEquals(10L, dto.id());
        assertEquals(20L, dto.leagueID());
        assertEquals(30L, dto.team1ID());
        assertEquals(40L, dto.team2ID());
        assertEquals(30L, dto.winningTeamID());
        assertEquals("COMPLETED", dto.status());
        assertEquals("2030-06-01T18:00:00Z", dto.time());
        assertEquals("State Pen", dto.location());
    }

    @Test
    @Order(4)
    void testTeamCreateDTOAccessors() {
        TeamCreateDTO dto = new TeamCreateDTO("Hawks", "Basketball", 2L);
        assertEquals("Hawks", dto.teamName());
        assertEquals("Basketball", dto.sport());
        assertEquals(2L, dto.leagueId());
    }

    @Test
    @Order(5)
    void testTeamResponseDTOAccessors() {
        TeamResponseDTO dto = new TeamResponseDTO(99L, "Hawks", "Basketball", 2L);
        assertEquals(99L, dto.id());
        assertEquals("Hawks", dto.name());
        assertEquals("Basketball", dto.sport());
        assertEquals(2L, dto.leagueId());
    }

    @Test
    @Order(6)
    void testTeamMemberResponseDTOAccessors() {
        TeamMemberResponseDTO dto = new TeamMemberResponseDTO(
                42L, "Mike_Rotch", 5L);
        assertEquals(42L, dto.userId());
        assertEquals("Mike_Rotch", dto.username());
        assertEquals(5L, dto.permissions());
    }

    @Test
    @Order(7)
    void testLeagueDTOAccessors() {
        LeagueDTO dto = new LeagueDTO(
                7L, "Hugh_Jass", 3L, "The Salty Spitoon",
                "Tough Guy Stuff", 69420, "TX");
        assertEquals(7L, dto.id());
        assertEquals("Hugh_Jass", dto.commissionerUsername());
        assertEquals(3L, dto.commissionerId());
        assertEquals("The Salty Spitoon", dto.name());
        assertEquals("Tough Guy Stuff", dto.sport());
        assertEquals(69420, dto.zipcode());
        assertEquals("TX", dto.state());
    }

    @Test
    @Order(8)
    void testEqualityDifferentTypes() {
        UserDTO user = new UserDTO(1L, "x", "y@y.com", 0L);
        TeamCreateDTO team = new TeamCreateDTO("x", "y", 1L);
        assertNotEquals(user, team, "Different record types should never be equal");
    }

    @Test
    @Order(9)
    void testToStringNotEmpty() {
        UserDTO dto = new UserDTO(1L, "x", "y@y.com", 0L);
        String s = dto.toString();
        assertNotNull(s);
        assertFalse(s.isEmpty());
    }
}