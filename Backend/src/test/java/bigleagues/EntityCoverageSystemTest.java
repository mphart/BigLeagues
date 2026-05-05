package bigleagues;

import org.junit.jupiter.api.*;

import bigleagues.games.Game;
import bigleagues.games.GameDTO;
import bigleagues.games.GameStatus;
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueDTO;
import bigleagues.leagues.LeagueMember;
import bigleagues.teams.Team;
import bigleagues.teams.TeamCreateDTO;
import bigleagues.teams.TeamMember;
import bigleagues.teams.TeamResponseDTO;
import bigleagues.users.Password;
import bigleagues.users.Permissions;
import bigleagues.users.User;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class EntityCoverageSystemTest {

    // ---------- User entity ----------

    @Test
    @Order(1)
    void testUser_noArgsAndSetters() {
        User u = new User();
        u.setUsername("Mike_Hawk");
        u.setEmail("mike@hawk.com");
        u.setName("Mike Hawk");
        u.setZipcode(50010);
        u.setState("IA");
        u.setPermissions(7L);
        u.setIfActive(true);

        assertEquals("Mike_Hawk", u.getUsername());
        assertEquals("mike@hawk.com", u.getEmail());
        assertEquals("Mike Hawk", u.getName());
        assertEquals(50010, u.getZipcode());
        assertEquals("IA", u.getState());
        assertEquals(7L, u.getPermissions());
        assertTrue(u.isIfActive());
    }

    @Test
    @Order(2)
    void testUser_sevenArgConstructor() {
        Password pw = new Password();
        pw.setPassword("secret");
        User u = new User("Hugh Jass", "Hugh_Jass", "hugh@x.com", "IA", 50010, 4L, pw);
        assertEquals("Hugh Jass", u.getName());
        assertEquals("Hugh_Jass", u.getUsername());
        assertEquals("hugh@x.com", u.getEmail());
        assertEquals("IA", u.getState());
        assertEquals(50010, u.getZipcode());
        assertEquals(4L, u.getPermissions());
        assertSame(pw, u.getPassword(), "Constructor sets the password directly");
    }

    @Test
    @Order(3)
    void testUser_setPasswordBackrefsUser() {
        User u = new User();
        Password pw = new Password();
        u.setPassword(pw);
        assertSame(u, pw.getUser(),
                "setPassword should backreference the User on the Password");
    }

    @Test
    @Order(4)
    void testUser_setPasswordNullDoesNotCrash() {
        User u = new User();
        u.setPassword(null);
        assertNull(u.getPassword());
    }

    @Test
    @Order(5)
    void testUser_allArgsConstructor() {
        Password pw = new Password();
        User u = new User(99L, "Anita_Bath", pw, "anita@bath.com",
                "Anita Bath", 50012, "IA", true, 3L);
        assertEquals(99L, u.getId());
        assertEquals("Anita_Bath", u.getUsername());
        assertEquals(50012, u.getZipcode());
        assertEquals(3L, u.getPermissions());
    }

    // ---------- League entity ----------

    @Test
    @Order(6)
    void testLeague_constructorsAndAddMember() {
        User commish = new User();
        commish.setUsername("Commish_Carl");
        League l = new League("Tough League", commish, commish,
                50010, "IA", true, "Mud Wrestling");

        assertEquals("Tough League", l.getName());
        assertEquals(commish, l.getCommissioner());
        assertEquals(commish, l.getCreatedBy());
        assertEquals(50010, l.getZipcode());
        assertEquals("IA", l.getState());
        assertTrue(l.isIfActive());
        assertEquals("Mud Wrestling", l.getSport());

        User member = new User();
        member.setUsername("Joe_Mama");
        l.addMember(member, 4L);

        assertEquals(1, l.getMembers().size());
        LeagueMember lm = l.getMembers().get(0);
        assertEquals(member, lm.getUser());
        assertEquals(l, lm.getLeague());
        assertEquals(4L, lm.getPermissions());
    }

    @Test
    @Order(7)
    void testLeague_toDTO() {
        User commish = new User();
        commish.setId(7L);
        commish.setUsername("Big_Boss");
        League l = new League("DTO League", commish, commish, 99, "TX", true, "Boxing");
        l.setId(42L);

        LeagueDTO dto = l.toDTO();
        assertEquals(42L, dto.id());
        assertEquals("Big_Boss", dto.commissionerUsername());
        assertEquals(7L, dto.commissionerId());
        assertEquals("DTO League", dto.name());
        assertEquals("Boxing", dto.sport());
        assertEquals(99, dto.zipcode());
        assertEquals("TX", dto.state());
    }

    @Test
    @Order(8)
    void testLeague_settersDirectly() {
        League l = new League();
        l.setName("Setter League");
        l.setSport("Cricket");
        l.setZipcode(123);
        l.setState("CA");
        l.setIfActive(false);
        assertFalse(l.isIfActive());
        assertEquals("Setter League", l.getName());
        assertEquals("Cricket", l.getSport());
        assertEquals(123, l.getZipcode());
        assertEquals("CA", l.getState());
    }

    // ---------- Team entity ----------

    @Test
    @Order(9)
    void testTeam_constructorAndDtos() {
        League l = new League();
        l.setId(11L);
        Team t = new Team("Mud Patties", "Mud Wrestling", l);
        t.setId(5L);

        assertEquals("Mud Patties", t.getName());
        assertEquals("Mud Wrestling", t.getSport());
        assertEquals(l, t.getLeague());
        assertEquals(5L, t.getId());

        TeamCreateDTO create = t.toDTO();
        assertEquals("Mud Patties", create.teamName());
        assertEquals("Mud Wrestling", create.sport());
        assertEquals(11L, create.leagueId());

        TeamResponseDTO resp = t.toResDTO();
        assertEquals(5L, resp.id());
        assertEquals("Mud Patties", resp.name());
        assertEquals("Mud Wrestling", resp.sport());
        assertEquals(11L, resp.leagueId());
    }

    @Test
    @Order(10)
    void testTeam_allArgsAndNoArgs() {
        League l = new League();
        Team t = new Team(7L, "Whomping Willows", "Quidditch", l);
        assertEquals(7L, t.getId());
        Team t2 = new Team();
        t2.setName("Empty");
        assertEquals("Empty", t2.getName());
    }

    // ---------- TeamMember entity ----------

    @Test
    @Order(11)
    void testTeamMember_settersAndPermissions() {
        TeamMember tm = new TeamMember();
        Team t = new Team();
        User u = new User();
        tm.setTeam(t);
        tm.setUser(u);
        tm.setPermissions(8L);
        tm.setId(99L);

        assertEquals(t, tm.getTeam());
        assertEquals(u, tm.getUser());
        assertEquals(8L, tm.getPermissions());
        assertEquals(99L, tm.getId());
    }

    // ---------- LeagueMember entity ----------

    @Test
    @Order(12)
    void testLeagueMember_settersAndPermissions() {
        LeagueMember lm = new LeagueMember();
        League l = new League();
        User u = new User();
        lm.setLeague(l);
        lm.setUser(u);
        lm.setPermissions(2L);
        assertEquals(l, lm.getLeague());
        assertEquals(u, lm.getUser());
        assertEquals(2L, lm.getPermissions());
    }

    // ---------- Game entity ----------

    @Test
    @Order(13)
    void testGame_fiveArgConstructorDefaultsScheduled() {
        Instant t = Instant.now().plusSeconds(3600);
        Game g = new Game(1L, 100L, 200L, t, "Stadium A");
        assertEquals(1L, g.getLeagueID());
        assertEquals(100L, g.getTeam1ID());
        assertEquals(200L, g.getTeam2ID());
        assertEquals(t, g.getTime());
        assertEquals("Stadium A", g.getLocation());
        assertEquals(GameStatus.SCHEDULED, g.getStatus(),
                "Default status from 5-arg constructor must be SCHEDULED");
        assertNull(g.getWinningTeamID());
    }

    @Test
    @Order(14)
    void testGame_settersAndStatusTransition() {
        Game g = new Game(1L, 100L, 200L, Instant.now(), "Loc");
        g.setStatus(GameStatus.IN_PROGRESS);
        assertEquals(GameStatus.IN_PROGRESS, g.getStatus());

        g.setStatus(GameStatus.COMPLETED);
        g.setWinningTeamID(100L);
        assertEquals(GameStatus.COMPLETED, g.getStatus());
        assertEquals(100L, g.getWinningTeamID());
    }

    @Test
    @Order(15)
    void testGame_toDTO() {
        Instant t = Instant.parse("2026-05-05T18:30:00Z");
        Game g = new Game(1L, 100L, 200L, t, "Stadium B");
        g.setGameID(77L);
        g.setStatus(GameStatus.IN_PROGRESS);

        GameDTO dto = g.toDTO();
        assertEquals(77L, dto.id());
        assertEquals(1L, dto.leagueID());
        assertEquals(100L, dto.team1ID());
        assertEquals(200L, dto.team2ID());
        assertEquals("IN_PROGRESS", dto.status());
        assertEquals("Stadium B", dto.location());
        assertEquals(t.toString(), dto.time());
    }

    @Test
    @Order(16)
    void testGame_noArgsConstructor() {
        Game g = new Game();
        g.setGameID(1L);
        g.setStatus(GameStatus.SCHEDULED);
        assertEquals(1L, g.getGameID());
    }

    // ---------- GameStatus enum ----------

    @Test
    @Order(17)
    void testGameStatus_values() {
        assertEquals(3, GameStatus.values().length);
        assertEquals(GameStatus.SCHEDULED, GameStatus.valueOf("SCHEDULED"));
        assertEquals(GameStatus.IN_PROGRESS, GameStatus.valueOf("IN_PROGRESS"));
        assertEquals(GameStatus.COMPLETED, GameStatus.valueOf("COMPLETED"));
    }

    @Test
    @Order(18)
    void testGameStatus_invalidValueOf() {
        assertThrows(IllegalArgumentException.class,
                () -> GameStatus.valueOf("CANCELLED"));
    }

    // ---------- Password entity ----------

    @Test
    @Order(19)
    void testPassword_allFields() {
        Password p = new Password();
        p.setId(13L);
        p.setPassword("rotated_pw");
        User u = new User();
        p.setUser(u);

        assertEquals(13L, p.getId());
        assertEquals("rotated_pw", p.getPassword());
        assertSame(u, p.getUser());
    }

    // ---------- Permissions class ----------

    @Test
    @Order(20)
    void testPermissions_constructorListAndToBits() {
        Permissions p = new Permissions(java.util.List.of(
                Permissions.Role.BET, Permissions.Role.AI_CHAT));
        long bits = p.toBits();
        // Bits should match those exact role ordinals
        long expected = (1L << Permissions.Role.BET.ordinal())
                | (1L << Permissions.Role.AI_CHAT.ordinal());
        assertEquals(expected, bits);
    }

    @Test
    @Order(21)
    void testPermissions_constructorBitsRoundTrip() {
        long bits = (1L << Permissions.Role.MANAGE_KEYS.ordinal())
                | (1L << Permissions.Role.VIEW_KEYS.ordinal());
        Permissions p = new Permissions(bits);
        assertEquals(bits, p.toBits(),
                "Permissions(long).toBits() should be idempotent");
    }

    @Test
    @Order(22)
    void testPermissions_zeroBitsHasNoRoles() {
        Permissions p = new Permissions(0L);
        assertEquals(0L, p.toBits());
    }

    @Test
    @Order(23)
    void testPermissions_requiresFactory() {
        Permissions p = Permissions.requires(
                Permissions.Role.CREATE_LEAGUE, Permissions.Role.MODIFY_LEAGUE);
        long expected = (1L << Permissions.Role.CREATE_LEAGUE.ordinal())
                | (1L << Permissions.Role.MODIFY_LEAGUE.ordinal());
        assertEquals(expected, p.toBits());
    }

    @Test
    @Order(24)
    void testPermissions_checkOrAdminBypass() {
        long adminOnly = 1L << Permissions.Role.ADMIN.ordinal();
        // ADMIN should bypass any required perm — even ones not in the bitmask
        assertTrue(Permissions.check_or(adminOnly,
                Permissions.requires(Permissions.Role.SETTLE_BET)));
    }

    @Test
    @Order(25)
    void testPermissions_checkOrMatchingRole() {
        long withBet = 1L << Permissions.Role.BET.ordinal();
        assertTrue(Permissions.check_or(withBet,
                Permissions.requires(Permissions.Role.BET)));
        // Required role NOT held → false
        assertFalse(Permissions.check_or(withBet,
                Permissions.requires(Permissions.Role.MANAGE_DEPLOYMENT)));
    }

    @Test
    @Order(26)
    void testPermissions_checkOrUnionMatch() {
        long withDelete = 1L << Permissions.Role.DELETE_GAME.ordinal();
        // requires(VIEW_GAME OR DELETE_GAME) should pass since DELETE_GAME is held
        assertTrue(Permissions.check_or(withDelete,
                Permissions.requires(Permissions.Role.VIEW_GAME, Permissions.Role.DELETE_GAME)));
    }

    @Test
    @Order(27)
    void testPermissions_RoleEnumHasExpectedConstants() {
        // Sanity: enum has all known roles. Just touch a representative few.
        assertNotNull(Permissions.Role.valueOf("ADMIN"));
        assertNotNull(Permissions.Role.valueOf("BET"));
        assertNotNull(Permissions.Role.valueOf("SETTLE_BET"));
        assertNotNull(Permissions.Role.valueOf("VIEW_REQUIRED_STATS"));
        assertNotNull(Permissions.Role.valueOf("MANAGE_DEPLOYMENT"));
        assertNotNull(Permissions.Role.valueOf("VIEW_KEYS"));
    }
}