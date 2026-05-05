package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import bigleagues.teams.Team;
import bigleagues.teams.TeamRepository;
import bigleagues.teams.TeamCreateDTO;
import bigleagues.teams.TeamResponseDTO;
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;
import bigleagues.auth.RefreshTokenRepository;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class TeamEntitySystemTest {

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private LeagueRepository leagueRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    private League weenieHutLeague;

    @BeforeEach
    void setup() {
        refreshTokenRepository.deleteAll();
        teamRepository.deleteAll();
        leagueRepository.deleteAll();
        userRepository.deleteAll();

        User patrickStarr = seedUser("Patrick_Starr", "patrick@bikinibottom.com");
        weenieHutLeague = seedLeague("Weenie Hut General", patrickStarr);
    }

    @Test
    @Order(1)
    void testThreeArgConstructor() {
        Team mudPatties = new Team("Mud Patties", "Mud Wrestling", weenieHutLeague);

        assertEquals("Mud Patties", mudPatties.getName(), "Name should be set via constructor");
        assertEquals("Mud Wrestling", mudPatties.getSport(), "Sport should be set via constructor");
        assertEquals(weenieHutLeague, mudPatties.getLeague(), "League should be set via constructor");
        assertNull(mudPatties.getId(), "ID should be null until persisted");
    }

    @Test
    @Order(2)
    void testToDTOConversion() {
        Team beefyBois = new Team("Beefy Bois", "Football", weenieHutLeague);
        Team saved = teamRepository.saveAndFlush(beefyBois);

        TeamCreateDTO dto = saved.toDTO();

        assertNotNull(dto, "DTO should not be null");
        assertEquals("Beefy Bois", dto.teamName(), "DTO teamName should match");
        assertEquals("Football", dto.sport(), "DTO sport should match");
        assertEquals(weenieHutLeague.getId(), dto.leagueId(), "DTO leagueId should match");
    }

    @Test
    @Order(3)
    void testToResDTOConversion() {
        Team rippedRascals = new Team("Ripped Rascals", "Powerlifting", weenieHutLeague);
        Team saved = teamRepository.saveAndFlush(rippedRascals);

        TeamResponseDTO dto = saved.toResDTO();

        assertNotNull(dto, "Response DTO should not be null");
        assertEquals(saved.getId(), dto.id(), "Response DTO id should match");
        assertEquals("Ripped Rascals", dto.name(), "Response DTO name should match");
        assertEquals("Powerlifting", dto.sport(), "Response DTO sport should match");
        assertEquals(weenieHutLeague.getId(), dto.leagueId(), "Response DTO leagueId should match");
    }

    @Test
    @Order(4)
    void testNullNameConstraint() {
        Team brokenTeam = new Team();
        brokenTeam.setSport("Soccer");
        brokenTeam.setLeague(weenieHutLeague);
        // name is intentionally null

        assertThrows(DataIntegrityViolationException.class, () -> {
            teamRepository.saveAndFlush(brokenTeam);
        }, "Saving a Team with a null name should violate the NOT NULL constraint");
    }

    @Test
    @Order(5)
    void testNullSportConstraint() {
        Team brokenTeam = new Team();
        brokenTeam.setName("No Sport Squad");
        brokenTeam.setLeague(weenieHutLeague);
        // sport is intentionally null

        assertThrows(DataIntegrityViolationException.class, () -> {
            teamRepository.saveAndFlush(brokenTeam);
        }, "Saving a Team with a null sport should violate the NOT NULL constraint");
    }

    @Test
    @Order(6)
    void testGetterSetterRoundTrip() {
        Team team = new Team();
        team.setId(42L);
        team.setName("The Krusty Krew");
        team.setSport("Burger Flipping");
        team.setLeague(weenieHutLeague);

        assertEquals(42L, team.getId());
        assertEquals("The Krusty Krew", team.getName());
        assertEquals("Burger Flipping", team.getSport());
        assertEquals(weenieHutLeague, team.getLeague());
    }

    // --- Helpers ---

    private User seedUser(String username, String email) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPermissions(0L);
        Password p = new Password();
        p.setPassword("fart123");
        u.setPassword(p);
        p.setUser(u);
        return userRepository.save(u);
    }

    private League seedLeague(String name, User commissioner) {
        String uniqueName = name + " " + UUID.randomUUID().toString().substring(0, 5);
        League l = new League(uniqueName, commissioner, commissioner, 69420, "TX", true, "Tough Guy Stuff");
        return leagueRepository.save(l);
    }
}